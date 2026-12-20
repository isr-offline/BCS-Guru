package isr.offlineproject.bcsguru.data

import java.util.regex.*

object MapDataUpdater {

    /** Safe group accessor for Java Matcher — groups are non-null after a successful find(). */
    private fun java.util.regex.Matcher.g(idx: Int): String = this.group(idx) ?: ""

    /**
     * Parses the custom map data string and updates the MapStore.
     * Format: 
     * <map{
     *   <path=id>//
     *     <stats (name="Name") value(percentage=X%)>
     *     <text (name="Name") value(list_text= Item(intro="...", description="..."), ...)>
     *     <number (name="Name") value(quantity=X, unit="...")>
     *   </path=id>//
     * }map>
     */
    fun parseAndUpdate(input: String) {
        val mapRegex = Pattern.compile("<map\\{(.*)\\}map>", Pattern.DOTALL)
        val pathRegex = Pattern.compile("<path=([^>]+)>//(.*?)</path=\\1>//", Pattern.DOTALL)
        
        val mapMatcher = mapRegex.matcher(input)
        if (!mapMatcher.find()) return

        val mapContent = mapMatcher.g(1)
        val pathMatcher = pathRegex.matcher(mapContent)

        while (pathMatcher.find()) {
            val pathId = pathMatcher.g(1).trim()
            val pathContent = pathMatcher.g(2)
            
            val metadata = mutableListOf<RegionMetadata>()
            
            // 1. Parse Stats
            val statRegex = Pattern.compile("<stats \\(name=\"([^\"]+)\"\\) value\\(percentage=([^%]+)%\\)>")
            val statMatcher = statRegex.matcher(pathContent)
            while (statMatcher.find()) {
                val name = statMatcher.g(1)
                val value = statMatcher.g(2).toFloatOrNull() ?: 0f
                metadata.add(RegionMetadata.Stat(name, value / 100f))
            }
            
            // 2. Parse Numbers
            val numberRegex = Pattern.compile("<number \\(name=\"([^\"]+)\"\\) value\\(quantity=([-?\\d.]+),\\s*unit=\"([^\"]+)\"\\)>")
            val numberMatcher = numberRegex.matcher(pathContent)
            while (numberMatcher.find()) {
                val name = numberMatcher.g(1)
                val quantity = numberMatcher.g(2).toDoubleOrNull() ?: 0.0
                val unit = numberMatcher.g(3).trim()
                metadata.add(RegionMetadata.Quantity(name, quantity, unit))
            }
            
            // 3. Parse Text Lists (Complex: Mujib(intro="...", description="..."))
            val textListRegex = Pattern.compile("<text \\(name=\"([^\"]+)\"\\) value\\(list_text=(.*?)\\)>", Pattern.DOTALL)
            val textListMatcher = textListRegex.matcher(pathContent)
            while (textListMatcher.find()) {
                val listName = textListMatcher.g(1)
                val itemsContent = textListMatcher.g(2)
                
                val items = mutableListOf<TextItem>()
                // Matches the name followed by parentheses containing keys like intro="..." and (description="...")
                val itemRegex = Pattern.compile("([^,\\s(]+)\\s*\\(\\s*intro\\s*=\\s*\"([^\"]*)\"\\s*(?:,\\s*\\(?description\\s*=\\s*\"([^\"]*)\"\\)?\\s*)?\\)")
                val itemMatcher = itemRegex.matcher(itemsContent)
                
                while (itemMatcher.find()) {
                    items.add(TextItem(
                        title = itemMatcher.g(1),
                        intro = itemMatcher.g(2),
                        description = itemMatcher.g(3) ?: ""
                    ))
                }
                metadata.add(RegionMetadata.TextList(listName, items))
            }

            // 4. Parse Timeline
            val timelineRegex = Pattern.compile("<timeline \\(name=\"([^\"]+)\"\\) value\\(list_events=(.*?)\\)>", Pattern.DOTALL)
            val timelineMatcher = timelineRegex.matcher(pathContent)
            while (timelineMatcher.find()) {
                val listName = timelineMatcher.g(1)
                val eventsContent = timelineMatcher.g(2)
                val events = mutableListOf<HistoryStep>()
                val eventRegex = Pattern.compile("Event\\(time=\"([^\"]*)\", info=\"([^\"]*)\"\\)")
                val eventMatcher = eventRegex.matcher(eventsContent)
                while (eventMatcher.find()) {
                    events.add(HistoryStep(eventMatcher.g(1), eventMatcher.g(2)))
                }
                metadata.add(RegionMetadata.Timeline(listName, events))
            }

            // 5. Parse Rank
            val rankRegex = Pattern.compile("<rank \\(name=\"([^\"]+)\"\\) value\\(pos=(\\d+), total=(\\d+), remark=\"([^\"]*)\"\\)>")
            val rankMatcher = rankRegex.matcher(pathContent)
            while (rankMatcher.find()) {
                metadata.add(RegionMetadata.RankPosition(rankMatcher.g(1), rankMatcher.g(2).toInt(), rankMatcher.g(3).toInt(), rankMatcher.g(4)))
            }

            // 6. Parse Weather
            val weatherRegex = Pattern.compile("<weather \\(name=\"([^\"]+)\"\\) value\\(max=(\\d+), min=(\\d+), rain=\"([^\"]*)\"\\)>")
            val weatherMatcher = weatherRegex.matcher(pathContent)
            while (weatherMatcher.find()) {
                metadata.add(RegionMetadata.Weather(weatherMatcher.g(1), weatherMatcher.g(2).toInt(), weatherMatcher.g(3).toInt(), weatherMatcher.g(4)))
            }

            // 7. Parse Tourism (Places)
            val tourismRegex = Pattern.compile("<places \\(name=\"([^\"]+)\"\\) value\\(list_spots=(.*?)\\)>", Pattern.DOTALL)
            val tourismMatcher = tourismRegex.matcher(pathContent)
            while (tourismMatcher.find()) {
                val listName = tourismMatcher.g(1)
                val spotsContent = tourismMatcher.g(2)
                val spots = mutableListOf<SpotItem>()
                val spotRegex = Pattern.compile("Spot\\(name=\"([^\"]*)\", category=\"([^\"]*)\"\\)")
                val spotMatcher = spotRegex.matcher(spotsContent)
                while (spotMatcher.find()) {
                    spots.add(SpotItem(spotMatcher.g(1), spotMatcher.g(2)))
                }
                metadata.add(RegionMetadata.Tourism(listName, spots))
            }

            // 8. Parse Economy
            val economyRegex = Pattern.compile("<economy \\(name=\"([^\"]+)\"\\) value\\(list_sectors=(.*?)\\)>", Pattern.DOTALL)
            val economyMatcher = economyRegex.matcher(pathContent)
            while (economyMatcher.find()) {
                val listName = economyMatcher.g(1)
                val sectorsContent = economyMatcher.g(2)
                val sectors = mutableListOf<EconomicSector>()
                val sectorRegex = Pattern.compile("Sector\\(name=\"([^\"]*)\", contribution=\"([^\"]*)\"\\)")
                val sectorMatcher = sectorRegex.matcher(sectorsContent)
                while (sectorMatcher.find()) {
                    sectors.add(EconomicSector(sectorMatcher.g(1), sectorMatcher.g(2)))
                }
                metadata.add(RegionMetadata.Economy(listName, sectors))
            }

            // 9. Parse Culture
            val cultureRegex = Pattern.compile("<culture \\(name=\"([^\"]+)\"\\) value\\(traditions=\"([^\"]*)\", foods=\"([^\"]*)\"\\)>")
            val cultureMatcher = cultureRegex.matcher(pathContent)
            while (cultureMatcher.find()) {
                val trads = cultureMatcher.g(2).split(",").map { it.trim() }
                val foods = cultureMatcher.g(3).split(",").map { it.trim() }
                metadata.add(RegionMetadata.Culture(cultureMatcher.g(1), trads, foods))
            }

            // 10. Parse Geography
            val geoRegex = Pattern.compile("<geo \\(name=\"([^\"]+)\"\\) value\\(rivers=\"([^\"]*)\", forest=([^%]+)%\\)>")
            val geoMatcher = geoRegex.matcher(pathContent)
            while (geoMatcher.find()) {
                val rivs = geoMatcher.g(2).split(",").map { it.trim() }
                val forest = geoMatcher.g(3).toFloatOrNull() ?: 0f
                metadata.add(RegionMetadata.Geography(geoMatcher.g(1), rivs, forest / 100f))
            }

            // 11. Parse Education
            val eduRegex = Pattern.compile("<education \\(name=\"([^\"]+)\"\\) value\\(unis=(\\d+), colleges=(\\d+), schools=(\\d+)\\)>")
            val eduMatcher = eduRegex.matcher(pathContent)
            while (eduMatcher.find()) {
                metadata.add(RegionMetadata.EducationStats(eduMatcher.g(1), eduMatcher.g(2).toInt(), eduMatcher.g(3).toInt(), eduMatcher.g(4).toInt()))
            }

            // 12. Parse Infrastructure
            val infraRegex = Pattern.compile("<infra \\(name=\"([^\"]+)\"\\) value\\(airport=(true|false), roads=\"([^\"]*)\", rail=(true|false)\\)>")
            val infraMatcher = infraRegex.matcher(pathContent)
            while (infraMatcher.find()) {
                metadata.add(RegionMetadata.Infrastructure(infraMatcher.g(1), infraMatcher.g(2).toBoolean(), infraMatcher.g(3), infraMatcher.g(4).toBoolean()))
            }

            // 13. Parse Contact
            val contactRegex = Pattern.compile("<contact \\(name=\"([^\"]+)\"\\) value\\(web=\"([^\"]*)\", sos=\"([^\"]*)\"\\)>")
            val contactMatcher = contactRegex.matcher(pathContent)
            while (contactMatcher.find()) {
                metadata.add(RegionMetadata.ContactPortal(contactMatcher.g(1), contactMatcher.g(2), contactMatcher.g(3)))
            }

            // 14. Parse Agriculture
            val agriRegex = Pattern.compile("<agri \\(name=\"([^\"]+)\"\\) value\\(crops=\"([^\"]*)\", livestock=\"([^\"]*)\", irrigation=\"([^\"]*)\"\\)>")
            val agriMatcher = agriRegex.matcher(pathContent)
            while (agriMatcher.find()) {
                val crops = agriMatcher.g(2).split(",").map { it.trim() }
                metadata.add(RegionMetadata.AgriData(agriMatcher.g(1), crops, agriMatcher.g(3), agriMatcher.g(4)))
            }

            // 15. Parse Population
            val popRegex = Pattern.compile("<pop \\(name=\"([^\"]+)\"\\) value\\(male=([^,]+), age=(\\d+), urban=([^%]+)%\\)>")
            val popMatcher = popRegex.matcher(pathContent)
            while (popMatcher.find()) {
                val male = popMatcher.g(2).toFloatOrNull() ?: 0.5f
                val age = popMatcher.g(3).toIntOrNull() ?: 0
                val urban = popMatcher.g(4).toIntOrNull() ?: 0
                metadata.add(RegionMetadata.PopulationInfo(popMatcher.g(1), male, age, urban))
            }

            // 16. Parse Natural Resources
            val natureRegex = Pattern.compile("<nature \\(name=\"([^\"]+)\"\\) value\\(minerals=\"([^\"]*)\", power=\"([^\"]*)\"\\)>")
            val natureMatcher = natureRegex.matcher(pathContent)
            while (natureMatcher.find()) {
                val minerals = natureMatcher.g(2).split(",").map { it.trim() }
                val power = natureMatcher.g(3).split(",").map { it.trim() }
                metadata.add(RegionMetadata.NatureResources(natureMatcher.g(1), minerals, power))
            }

            // 17. Parse Admin & Politics
            val adminRegex = Pattern.compile("<admin \\(name=\"([^\"]+)\"\\) value\\(constituency=\"([^\"]*)\", stronghold=\"([^\"]*)\", mayor=\"([^\"]*)\"\\)>")
            val adminMatcher = adminRegex.matcher(pathContent)
            while (adminMatcher.find()) {
                metadata.add(RegionMetadata.AdminPolitics(adminMatcher.g(1), adminMatcher.g(2), adminMatcher.g(3), adminMatcher.g(4)))
            }

            // 18. Parse Danger Zone (Hazards)
            val dangerRegex = Pattern.compile("<danger \\(name=\"([^\"]+)\"\\) value\\(flood=\"([^\"]*)\", cyclone=\"([^\"]*)\", drought=\"([^\"]*)\"\\)>")
            val dangerMatcher = dangerRegex.matcher(pathContent)
            while (dangerMatcher.find()) {
                metadata.add(RegionMetadata.DangerZone(dangerMatcher.g(1) ?: "", dangerMatcher.g(2) ?: "", dangerMatcher.g(3) ?: "", dangerMatcher.g(4) ?: ""))
            }
            
            updatePathMetadata(pathId, metadata)
        }
    }

    private fun updatePathMetadata(pathId: String, metadata: List<RegionMetadata>) {
        val updatedMaps = MapStore.library.maps.map { mapData ->
            val updatedPaths = mapData.paths.map { path ->
                if (path.id == pathId) {
                    path.copy(metadata = metadata)
                } else {
                    path
                }
            }
            mapData.copy(paths = updatedPaths)
        }
        
        // Update the reactive state
        MapStore.library = MapStore.library.copy(maps = updatedMaps)
    }

    // Persistence Logic
    private const val PREFS_NAME = "map_data_prefs"
    private const val KEY_DSL_DATA = "saved_dsl_data"

    fun saveLatestDsl(context: android.content.Context, dsl: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, android.content.Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_DSL_DATA, dsl).apply()
    }

    fun loadAndApplySavedDsl(context: android.content.Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, android.content.Context.MODE_PRIVATE)
        val savedDsl = prefs.getString(KEY_DSL_DATA, null)
        if (!savedDsl.isNullOrBlank()) {
            parseAndUpdate(savedDsl)
        }
    }
}
