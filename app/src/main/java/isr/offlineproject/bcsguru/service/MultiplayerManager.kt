package isr.offlineproject.bcsguru.service

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.util.Log
import com.google.gson.Gson
import isr.offlineproject.bcsguru.model.Question
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintWriter
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.atomic.AtomicBoolean

class MultiplayerManager(private val context: Context) {
    private val TAG = "MultiplayerManager"
    private val SERVICE_TYPE = "_bcsguru_battle._tcp."
    private val SERVICE_NAME = "BCS_Guru_Battle"
    
    private val nsdManager by lazy { context.getSystemService(Context.NSD_SERVICE) as NsdManager }
    private val gson = Gson()
    private val isRunning = AtomicBoolean(false)
    
    // Use a single managed scope for all coroutines
    private var scope: CoroutineScope? = null
    
    private var serverSocket: ServerSocket? = null
    private var clientSocket: Socket? = null
    private var writer: PrintWriter? = null
    private var reader: BufferedReader? = null
    
    private var registrationListener: NsdManager.RegistrationListener? = null
    private var discoveryListener: NsdManager.DiscoveryListener? = null
    
    var onServiceDiscovered: ((NsdServiceInfo) -> Unit)? = null
    var onConnected: (() -> Unit)? = null
    var onMessageReceived: ((MultiplayerMessage) -> Unit)? = null
    var onDisconnected: (() -> Unit)? = null
    var onError: ((String) -> Unit)? = null
    var onHostStarted: ((String, Int) -> Unit)? = null

    sealed class MultiplayerMessage {
        data class GameInit(
            val topic: String?, 
            val questions: List<Question>, 
            val timeLimitSeconds: Int = 120,
            val competitionName: String = "BCS Master Battle",
            val negativeMarkingEnabled: Boolean = false
        ) : MultiplayerMessage()
        data class StartGame(val timestamp: Long) : MultiplayerMessage()
        data class PlayerProgress(val questionIndex: Int, val score: Double) : MultiplayerMessage()
        data class GameFinished(val finalScore: Double) : MultiplayerMessage()
        data class AuthRequest(val requiresPassword: Boolean) : MultiplayerMessage()
        data class AuthResponse(val password: String) : MultiplayerMessage()
        data class AuthResult(val success: Boolean, val message: String? = null) : MultiplayerMessage()
        data class Ping(val timestamp: Long) : MultiplayerMessage()
    }

    private val writeMutex = kotlinx.coroutines.sync.Mutex()
    
    private data class NetworkWrapper(val type: String, val payload: com.google.gson.JsonElement)

    private fun createScope(): CoroutineScope {
        scope?.cancel()
        val newScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope = newScope
        return newScope
    }

    fun hostGame(competitionName: String = SERVICE_NAME, password: String? = null) {
        cleanupNetworking()
        isRunning.set(true)
        
        if (!isNetworkAvailable()) {
            onError?.invoke("নেটওয়ার্ক পাওয়া যাচ্ছে না। WiFi বা Hotspot চালু করুন।")
            return
        }

        val currentScope = createScope()
        currentScope.launch {
            try {
                val ss = ServerSocket(0).also {
                    it.soTimeout = 120_000 // 2 min timeout waiting for client
                }
                serverSocket = ss
                val port = ss.localPort
                Log.d(TAG, "Server listening on port: $port")
                
                // Parallelize background tasks to speed up accept()
                launch {
                    registerService(port, competitionName, password != null)
                }
                
                launch {
                    val ip = getLocalIpAddress()
                    if (ip != null) {
                        withContext(Dispatchers.Main) {
                            onHostStarted?.invoke(ip, port)
                        }
                    }
                }
                
                val accepted = (serverSocket ?: throw Exception("Server socket closed unexpectedly")).accept()
                Log.d(TAG, "Client connected from: ${accepted.inetAddress.hostAddress}")
                
                accepted.tcpNoDelay = true
                accepted.keepAlive = true
                accepted.soTimeout = 60_000 // 60s for handshake
                
                clientSocket = accepted
                setupStreams(accepted)

                // AUTH HANDSHAKE
                if (!password.isNullOrBlank()) {
                    doSendMessage(MultiplayerMessage.AuthRequest(true))
                    
                    var authed = false
                    while (!authed) {
                        val line = reader?.readLine() ?: throw Exception("Client disconnected")
                        val wrapper = gson.fromJson(line, NetworkWrapper::class.java)
                        
                        when (wrapper.type) {
                            "AUTH_RESPONSE" -> {
                                val resp = gson.fromJson(wrapper.payload, MultiplayerMessage.AuthResponse::class.java)
                                if (resp.password == password) {
                                    doSendMessage(MultiplayerMessage.AuthResult(true))
                                    authed = true
                                } else {
                                    doSendMessage(MultiplayerMessage.AuthResult(false, "ভুল পাসওয়ার্ড!"))
                                    throw Exception("Authentication failed")
                                }
                            }
                            "PING" -> {
                                // Ignore pings during handshake
                                Log.d(TAG, "Skipping ping during auth handshake")
                            }
                            else -> throw Exception("Unexpected message during auth: ${wrapper.type}")
                        }
                    }
                } else {
                    doSendMessage(MultiplayerMessage.AuthRequest(false))
                }
                
                withContext(Dispatchers.Main) {
                    onConnected?.invoke()
                }
                
                startListening(currentScope)
            } catch (e: Exception) {
                if (isRunning.get()) {
                    Log.e(TAG, "Error hosting game: ${e.message}", e)
                    withContext(Dispatchers.Main) {
                        onError?.invoke("Hosting failed: ${e.message}")
                    }
                }
            }
        }
    }

    fun discoverGames() {
        // Only clean up discovery, NOT an active connection
        try {
            discoveryListener?.let { nsdManager.stopServiceDiscovery(it) }
        } catch (_: Exception) {}
        discoveryListener = null
        isRunning.set(true)
        
        discoveryListener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(regType: String) {
                Log.d(TAG, "Service discovery started")
            }

            override fun onServiceFound(service: NsdServiceInfo) {
                Log.d(TAG, "Service found: ${service.serviceName} type: ${service.serviceType}")
                if (service.serviceType.contains("_bcsguru_battle")) {
                    onServiceDiscovered?.invoke(service)
                }
            }

            override fun onServiceLost(service: NsdServiceInfo) {
                Log.d(TAG, "Service lost: ${service.serviceName}")
            }

            override fun onDiscoveryStopped(serviceType: String) {
                Log.i(TAG, "Discovery stopped: $serviceType")
            }

            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                Log.e(TAG, "Discovery failed: Error code:$errorCode")
                try { nsdManager.stopServiceDiscovery(this) } catch (_: Exception) {}
            }

            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {
                Log.e(TAG, "Stop discovery failed: Error code:$errorCode")
            }
        }
        
        nsdManager.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, discoveryListener)
    }

    @Suppress("DEPRECATION")
    fun connectToService(service: NsdServiceInfo) {
        Log.d(TAG, "Attempting to resolve: ${service.serviceName}")
        nsdManager.resolveService(service, object : NsdManager.ResolveListener {
            override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                Log.e(TAG, "Resolve failed: $errorCode")
                onError?.invoke("Failed to resolve host (error: $errorCode)")
            }

            @Suppress("DEPRECATION")
            override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                Log.d(TAG, "Resolved: host=${serviceInfo.host}, port=${serviceInfo.port}")
                
                // Stop discovery after resolving
                try {
                    discoveryListener?.let { nsdManager.stopServiceDiscovery(it) }
                } catch (_: Exception) {}
                
                isRunning.set(true)
                val currentScope = createScope()
                currentScope.launch {
                    try {
                        val socket = Socket()
                        socket.connect(
                            java.net.InetSocketAddress(serviceInfo.host, serviceInfo.port),
                            30_000 // 30s connect timeout
                        )
                        socket.tcpNoDelay = true
                        socket.keepAlive = true
                        socket.soTimeout = 60_000 // 60s read timeout
                        
                        clientSocket = socket
                        setupStreams(socket)
                        Log.d(TAG, "Connected to host successfully")
                        
                        startListening(currentScope)

                        withContext(Dispatchers.Main) {
                            onConnected?.invoke()
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "Error connecting to server: ${e.message}", e)
                        withContext(Dispatchers.Main) {
                            onError?.invoke("Connection failed: ${e.message}")
                        }
                    }
                }
            }
        })
    }

    fun connectToDirectAddress(host: String, port: Int) {
        isRunning.set(true)
        val currentScope = createScope()
        currentScope.launch {
            try {
                val socket = Socket()
                socket.connect(
                    java.net.InetSocketAddress(host, port),
                    30_000
                )
                socket.tcpNoDelay = true
                socket.keepAlive = true
                socket.soTimeout = 60_000
                
                clientSocket = socket
                setupStreams(socket)
                Log.d(TAG, "Connected to direct address successfully")
                
                startListening(currentScope)

                withContext(Dispatchers.Main) {
                    onConnected?.invoke()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error connecting directly: ${e.message}", e)
                withContext(Dispatchers.Main) {
                    onError?.invoke("Connection failed: ${e.message}")
                }
            }
        }
    }

    fun sendMessage(message: MultiplayerMessage) {
        scope?.launch {
            writeMutex.withLock {
                doSendMessage(message)
            }
        }
    }

    suspend fun sendMessageSync(message: MultiplayerMessage) {
        writeMutex.withLock {
            doSendMessage(message)
        }
    }

    private fun doSendMessage(message: MultiplayerMessage) {
        try {
            val type = when (message) {
                is MultiplayerMessage.GameInit -> "GAME_INIT"
                is MultiplayerMessage.StartGame -> "START_GAME"
                is MultiplayerMessage.PlayerProgress -> "PROGRESS"
                is MultiplayerMessage.GameFinished -> "FINISHED"
                is MultiplayerMessage.AuthRequest -> "AUTH_REQUEST"
                is MultiplayerMessage.AuthResponse -> "AUTH_RESPONSE"
                is MultiplayerMessage.AuthResult -> "AUTH_RESULT"
                is MultiplayerMessage.Ping -> "PING"
            }
            val payload = gson.toJsonTree(message)
            val wrapper = NetworkWrapper(type, payload)
            
            writer?.let {
                // Stream JSON directly to writer to save memory
                gson.toJson(wrapper, it)
                it.println() // Newline for readLine()
                it.flush()
                Log.d(TAG, "Sent message: $type")
            } ?: Log.e(TAG, "Writer is null, can't send $type")
        } catch (e: Exception) {
            Log.e(TAG, "Error sending message: ${e.message}", e)
        }
    }

    private fun startListening(parentScope: CoroutineScope) {
        parentScope.launch {
            Log.d(TAG, "Starting message listener loop")
            while (isActive && isRunning.get()) {
                try {
                    val line = reader?.readLine()
                    if (line == null) {
                        Log.d(TAG, "readLine() returned null — peer disconnected")
                        break
                    }
                    Log.d(TAG, "Received raw: ${line.take(100)}...")
                    val wrapper = gson.fromJson(line, NetworkWrapper::class.java)
                    val message = when (wrapper.type) {
                        "GAME_INIT" -> gson.fromJson(wrapper.payload, MultiplayerMessage.GameInit::class.java)
                        "START_GAME" -> gson.fromJson(wrapper.payload, MultiplayerMessage.StartGame::class.java)
                        "PROGRESS" -> gson.fromJson(wrapper.payload, MultiplayerMessage.PlayerProgress::class.java)
                        "FINISHED" -> gson.fromJson(wrapper.payload, MultiplayerMessage.GameFinished::class.java)
                        "AUTH_REQUEST" -> gson.fromJson(wrapper.payload, MultiplayerMessage.AuthRequest::class.java)
                        "AUTH_RESPONSE" -> gson.fromJson(wrapper.payload, MultiplayerMessage.AuthResponse::class.java)
                        "AUTH_RESULT" -> gson.fromJson(wrapper.payload, MultiplayerMessage.AuthResult::class.java)
                        "PING" -> gson.fromJson(wrapper.payload, MultiplayerMessage.Ping::class.java)
                        else -> null
                    }
                    message?.let { 
                        withContext(Dispatchers.Main) {
                            onMessageReceived?.invoke(it) 
                        }
                    }
                } catch (e: java.net.SocketTimeoutException) {
                    // Read timeout is OK — send a ping to keep alive
                    Log.d(TAG, "Read timeout, sending ping...")
                    sendMessage(MultiplayerMessage.Ping(System.currentTimeMillis()))
                } catch (e: Exception) {
                    if (isRunning.get()) {
                        Log.e(TAG, "Error reading message: ${e.message}", e)
                    }
                    break
                }
            }
            if (isRunning.get()) {
                Log.d(TAG, "Listener loop ended — notifying disconnection")
                isRunning.set(false)
                withContext(Dispatchers.Main) {
                    onDisconnected?.invoke()
                }
            }
        }
    }

    private fun registerService(port: Int, name: String, hasPassword: Boolean) {
        val serviceInfo = NsdServiceInfo().apply {
            // Service names must be unique; NSD handles duplicates but we can prefix it
            serviceName = if (hasPassword) "🔒 $name" else name
            serviceType = SERVICE_TYPE
            setPort(port)
        }
        
        registrationListener = object : NsdManager.RegistrationListener {
            override fun onServiceRegistered(NsdServiceInfo: NsdServiceInfo) {
                Log.d(TAG, "Service registered: ${NsdServiceInfo.serviceName}")
            }

            override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                Log.e(TAG, "Registration failed: $errorCode")
                onError?.invoke("Service registration failed (code: $errorCode)")
            }

            override fun onServiceUnregistered(arg0: NsdServiceInfo) {
                Log.d(TAG, "Service unregistered")
            }

            override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                Log.e(TAG, "Unregistration failed: $errorCode")
            }
        }
        
        nsdManager.registerService(serviceInfo, NsdManager.PROTOCOL_DNS_SD, registrationListener)
    }

    private fun setupStreams(socket: Socket) {
        val out = java.io.BufferedWriter(java.io.OutputStreamWriter(socket.getOutputStream(), "UTF-8"), 65536)
        writer = PrintWriter(out, true)
        reader = BufferedReader(InputStreamReader(socket.getInputStream(), "UTF-8"), 65536)
        Log.d(TAG, "Streams set up for socket: ${socket.inetAddress.hostAddress}:${socket.port}")
    }

    private fun isNetworkAvailable(): Boolean {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) || 
               capabilities.hasTransport(android.net.NetworkCapabilities.TRANSPORT_ETHERNET)
    }

    private fun getLocalIpAddress(): String? {
        var fallbackIp: String? = null
        try {
            val interfaces = java.net.NetworkInterface.getNetworkInterfaces()
            while (interfaces != null && interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                val name = iface.name.lowercase()
                if (iface.isLoopback || !iface.isUp || name.contains("p2p") || name.contains("dummy")) continue
                
                // Prioritize wlan and eth interfaces
                val isPriority = name.startsWith("wlan") || name.startsWith("eth") || name.startsWith("en")
                
                val addresses = iface.inetAddresses
                while (addresses != null && addresses.hasMoreElements()) {
                    val addr = addresses.nextElement()
                    if (addr is java.net.Inet4Address) {
                        if (isPriority) return addr.hostAddress
                        // If not priority, keep it as fallback
                        fallbackIp = addr.hostAddress
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error getting local IP: ${e.message}")
        }
        return fallbackIp
    }

    private fun cleanupNetworking() {
        isRunning.set(false)
        scope?.cancel()
        scope = null
        try { registrationListener?.let { nsdManager.unregisterService(it) } } catch (_: Exception) {}
        try { discoveryListener?.let { nsdManager.stopServiceDiscovery(it) } } catch (_: Exception) {}
        try { writer?.close() } catch (_: Exception) {}
        try { reader?.close() } catch (_: Exception) {}
        try { clientSocket?.close() } catch (_: Exception) {}
        try { serverSocket?.close() } catch (_: Exception) {}
        registrationListener = null
        discoveryListener = null
        writer = null
        reader = null
        clientSocket = null
        serverSocket = null
    }

    fun stopAll() {
        Log.d(TAG, "stopAll() called")
        cleanupNetworking()
    }
}
