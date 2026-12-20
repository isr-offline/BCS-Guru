package isr.offlineproject.bcsguru.utils

import isr.offlineproject.bcsguru.data.convertBengaliToEnglishDigits
import isr.offlineproject.bcsguru.data.convertEnglishToBengaliDigits
import isr.offlineproject.bcsguru.data.toBengaliDigits
import isr.offlineproject.bcsguru.model.MathPracticeProblem
import isr.offlineproject.bcsguru.model.MathShortcut
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Generates real, auto-gradable practice problems for every math shortcut.
 *
 * Every shortcut id (MS001..MS128) maps to a dedicated generator that produces:
 *  - a fresh randomized word problem in Bengali
 *  - a numeric answer (when the problem type allows it) so the app can auto-check
 *  - a step-by-step solution teaching the shortcut
 */
object MathPracticeEngine {

    private fun bn(n: Number): String = toBengaliDigits(n)

    /** Zero-pads a number to 2 digits and converts to Bengali digits (ঘড়ির সময় ইত্যাদি). */
    private fun padBn(n: Int): String = convertEnglishToBengaliDigits(String.format("%02d", n))

    private fun fmt(n: Double, decimals: Int = 2): String {
        val factor = 10.0.pow(decimals)
        val rounded = round(n * factor) / factor
        return if (rounded == rounded.toLong().toDouble()) bn(rounded.toLong()) else bn(rounded)
    }

    private fun gcd(a: Int, b: Int): Int = if (b == 0) abs(a) else gcd(b, a % b)
    private fun lcm(a: Int, b: Int): Int = abs(a * b) / gcd(a, b)

    private fun divisorsOf(n: Int): List<Int> = (1..n).filter { n % it == 0 }

    fun generateForShortcut(shortcut: MathShortcut, seed: Int? = null): MathPracticeProblem {
        return generateById(shortcut.id, seed) ?: generateByCategory(shortcut.category, seed)
    }

    /**
     * Generates a problem from a random shortcut of [category] (or the whole library).
     *
     * [excludeIds] holds shortcuts the user has just seen: they are skipped so the same
     * topic does not repeat back-to-back, and the full pool is used again once every
     * shortcut in it has been seen.
     */
    fun generateRandom(
        allShortcuts: List<MathShortcut>,
        category: String? = null,
        excludeIds: Set<String> = emptySet(),
        seed: Int? = null
    ): MathPracticeProblem {
        val rng = seed?.let { Random(it) } ?: Random.Default
        val byCategory = if (category.isNullOrBlank() || category == "সব") {
            allShortcuts
        } else {
            allShortcuts.filter { it.category == category }
        }
        val pool = byCategory.ifEmpty { allShortcuts }
        if (pool.isEmpty()) return generateByCategory(category ?: "পাটিগণিত", seed)
        val fresh = pool.filter { it.id !in excludeIds }
        val shortcut = (fresh.ifEmpty { pool }).random(rng)
        return generateForShortcut(shortcut, rng.nextInt())
    }

    /**
     * Generates a practice problem directly from a shortcut id, without needing a
     * [MathShortcut] instance. Returns null only if the id is unknown, in which case
     * callers should fall back to [generateByCategory].
     */
    fun generateById(id: String, seed: Int? = null): MathPracticeProblem? {
        val rng = seed?.let { Random(it) } ?: Random.Default
        return when (id) {
            "MS001", "MS032", "MS107" -> priceIncreaseUsageDecrease(rng)
            "MS002" -> profitPercent(rng)
            "MS003" -> squareExpansion(rng)
            "MS004" -> menDaysWork(rng)
            "MS005" -> compoundInterest(rng)
            "MS006" -> triangleArea(rng)
            "MS007" -> primeFactor(rng)
            "MS008" -> simpleInterest(rng)
            "MS009" -> squareDiagonal(rng)
            "MS010", "MS038", "MS100" -> arithmeticSeriesSum(rng)
            "MS011" -> boatStreamSpeed(rng)
            "MS012" -> clockAngle(rng)
            "MS013" -> lcmGcdProduct(rng)
            "MS014" -> combinedWork(rng)
            "MS015" -> reciprocalSquare(rng)
            "MS016" -> reciprocalCube(rng)
            "MS017" -> trainCrossingPole(rng)
            "MS018" -> successiveDiscount(rng)
            "MS019" -> monkeyClimb(rng)
            "MS020" -> populationGrowth(rng)
            "MS021" -> rectangleAreaChange(rng)
            "MS022" -> oddSeriesSum(rng)
            "MS023" -> passFailVenn(rng)
            "MS024" -> cubeDiagonal(rng)
            "MS025" -> priceDecreaseUsageIncrease(rng)
            "MS026" -> mixtureRatio(rng)
            "MS027" -> ageProblem(rng)
            "MS028" -> pipeCistern(rng)
            "MS029" -> headLegs(rng)
            "MS030" -> squareDiffConsecutive(rng)
            "MS031" -> totalFailVenn(rng)
            "MS033" -> averageSpeedHarmonic(rng)
            "MS034" -> rectanglePerimeter(rng)
            "MS035" -> circleCircumference(rng)
            "MS036" -> circleArea(rng)
            "MS037" -> logPower(rng)
            "MS039" -> squareSeriesSum(rng)
            "MS040" -> cubeSeriesSum(rng)
            "MS041" -> mirrorTime(rng)
            "MS042" -> calendarDays(rng)
            "MS043" -> heronsArea(rng)
            "MS044" -> pythagorasHypotenuse(rng)
            "MS045" -> rhombusArea(rng)
            "MS046" -> cubeVolume(rng)
            "MS047" -> cylinderVolume(rng)
            "MS048" -> diceProbability(rng)
            "MS049" -> menNeeded(rng)
            "MS050" -> fourAb(rng)
            "MS051" -> twoA2B2(rng)
            "MS052" -> itemsProfit(rng)
            "MS053" -> onlyOneSubjectPass(rng)
            "MS054" -> oppositeTrains(rng)
            "MS055" -> sameDirectionTrains(rng)
            "MS056" -> outerPathArea(rng)
            "MS057" -> innerPathArea(rng)
            "MS058" -> factorMiddleTerm(rng)
            "MS059" -> exponentDivide(rng)
            "MS060" -> exponentMultiply(rng)
            "MS061" -> isoscelesArea(rng)
            "MS062" -> equilateralArea(rng)
            "MS063" -> polygonAngleSum(rng)
            "MS064" -> polygonDiagonals(rng)
            "MS065" -> divisibility11(rng)
            "MS066" -> divisibility3(rng)
            "MS067" -> multiplyBy5(rng)
            "MS068" -> multiplyBy25(rng)
            "MS069" -> sqrtEnding5(rng)
            "MS070" -> fractionCompare(rng)
            "MS071" -> samePriceLoss(rng)
            "MS072" -> doubleTimeSimple(rng)
            "MS073" -> wheelDistance(rng)
            "MS074" -> goldPurity(rng)
            "MS075" -> temperatureConvert(rng)
            "MS076" -> cuboidDiagonal(rng)
            "MS077" -> sphereSurface(rng)
            "MS078" -> setUnion(rng)
            "MS079" -> squareEnding5(rng)
            "MS080" -> multiplyBy11(rng)
            "MS081" -> boatStillSpeed(rng)
            "MS082" -> streamSpeed(rng)
            "MS083" -> oddSeriesSum(rng)
            "MS084" -> evenSeriesSum(rng)
            "MS085" -> thirdAngle(rng)
            "MS086" -> supplementaryAngle(rng)
            "MS087" -> complementaryAngle(rng)
            "MS088" -> arcLength(rng)
            "MS089" -> pascalRowSum(rng)
            "MS090" -> fractionToPercent(rng)
            "MS091" -> percentDenominator(rng)
            "MS092" -> cubeRootTrick(rng)
            "MS093" -> pyramidVolume(rng)
            "MS094" -> parallelogramArea(rng)
            "MS095" -> trapezoidArea(rng)
            "MS096" -> equilateralHeight(rng)
            "MS097" -> sumOfCubesEval(rng)
            "MS098" -> divisionRemainder(rng)
            "MS099" -> primeCount(rng)
            "MS101" -> crossMultiplication(rng)
            "MS102" -> sqrtApprox(rng)
            "MS103" -> boatDistanceFormula(rng)
            "MS104" -> alternateDaysWork(rng)
            "MS105" -> alligationRatio(rng)
            "MS106" -> populationDecline(rng)
            "MS108" -> logBaseChange(rng)
            "MS109" -> sinCosIdentity(rng)
            "MS110" -> tanFromSin(rng)
            "MS111" -> pythagoreanTripleFind(rng)
            "MS112" -> squareAreaFromDiagonal(rng)
            "MS113" -> rectangleDiagonal(rng)
            "MS114" -> sectorArea(rng)
            "MS115" -> principalFromInterest(rng)
            "MS116" -> rateFromInterest(rng)
            "MS117" -> percentAreaGrowth(rng, "বর্গক্ষেত্রের বাহু")
            "MS118" -> percentAreaGrowth(rng, "বৃত্তের ব্যাসার্ধ")
            "MS119" -> medianAreaSplit(rng)
            "MS120" -> diagonalBisectSum(rng)
            "MS121" -> perpBaseSwap(rng)
            "MS122" -> isoscelesRightHyp(rng)
            "MS123" -> zeroDivided(rng)
            "MS124" -> powerZero(rng)
            "MS125" -> fractionLcm(rng)
            "MS126" -> consecutiveSum(rng)
            "MS127" -> consecutiveProduct(rng)
            "MS128" -> consecutiveFromSum(rng)
            else -> null
        }?.copy(shortcutId = id)
    }

    private fun generateByCategory(category: String, seed: Int? = null): MathPracticeProblem {
        val rng = seed?.let { Random(it) } ?: Random.Default
        return when (category) {
            "পাটিগণিত" -> listOf(::profitPercent, ::menDaysWork, ::simpleInterest, ::combinedWork).random(rng)(rng)
            "জ্যামিতি" -> listOf(::triangleArea, ::squareDiagonal, ::clockAngle).random(rng)(rng)
            "বীজগণিত" -> listOf(::squareExpansion, ::reciprocalSquare, ::arithmeticSeriesSum).random(rng)(rng)
            "সংখ্যা তত্ত্ব" -> listOf(::lcmGcdProduct, ::arithmeticSeriesSum).random(rng)(rng)
            "পরিমিতি" -> listOf(::rectangleAreaChange, ::triangleArea).random(rng)(rng)
            "ত্রিকোণমিতি" -> trigonometryBasics(rng)
            "পরিসংখ্যান" -> statisticsMean(rng)
            else -> profitPercent(rng)
        }
    }

    /**
     * Auto-checks a user's answer against the problem's numeric answer.
     * Accepts Bengali OR English digits, ignores units/suffixes ("টাকা", "%", ইত্যাদি)
     * and compares the first number found in the input within [MathPracticeProblem.tolerance].
     */
    fun checkAnswer(problem: MathPracticeProblem, userInput: String): Boolean {
        val numeric = problem.numericAnswer ?: return false
        val cleaned = convertBengaliToEnglishDigits(userInput.trim())
            .replace(Regex("[^0-9.\\-+]"), " ")
        val firstNumber = Regex("-?[0-9]+(?:\\.[0-9]+)?").find(cleaned)?.value ?: return false
        val parsed = firstNumber.toDoubleOrNull() ?: return false
        return abs(parsed - numeric) <= problem.tolerance
    }

    // ------------------------------------------------------------------
    // পাটিগণিত — শতকরা, লাভ-ক্ষতি, সুদ, কাজ, গতি
    // ------------------------------------------------------------------

    private fun priceIncreaseUsageDecrease(rng: Random): MathPracticeProblem {
        val increase = rng.nextInt(5, 41)
        val usageDecrease = (increase.toDouble() / (100 + increase)) * 100
        return MathPracticeProblem(
            question = "একটি পণ্যের দাম ${bn(increase)}% বৃদ্ধি পেল। বাজেট ঠিক রাখতে ব্যবহার কত % কমাতে হবে?",
            steps = listOf(
                "সূত্র: ব্যবহার কমানো % = (বৃদ্ধি / (১০০ + বৃদ্ধি)) × ১০০",
                "হিসাব = (${bn(increase)} / ${bn(100 + increase)}) × ১০০",
                "= ${fmt(usageDecrease)}%"
            ),
            answer = "${fmt(usageDecrease)}%",
            numericAnswer = usageDecrease
        )
    }

    private fun priceDecreaseUsageIncrease(rng: Random): MathPracticeProblem {
        val decrease = rng.nextInt(5, 41)
        val usageIncrease = (decrease.toDouble() / (100 - decrease)) * 100
        return MathPracticeProblem(
            question = "একটি পণ্যের দাম ${bn(decrease)}% কমল। খরচ একই রাখতে ব্যবহার কত % বাড়াতে হবে?",
            steps = listOf(
                "সূত্র: ব্যবহার বৃদ্ধি % = (হ্রাস / (১০০ - হ্রাস)) × ১০০",
                "হিসাব = (${bn(decrease)} / ${bn(100 - decrease)}) × ১০০",
                "= ${fmt(usageIncrease)}%"
            ),
            answer = "${fmt(usageIncrease)}%",
            numericAnswer = usageIncrease
        )
    }

    private fun profitPercent(rng: Random): MathPracticeProblem {
        val cost = rng.nextInt(10, 51) * 10
        val profit = rng.nextInt(2, 11) * 10
        val sell = cost + profit
        val pct = (profit.toDouble() / cost) * 100
        return MathPracticeProblem(
            question = "একটি দ্রব্য ${bn(cost)} টাকায় কিনে ${bn(sell)} টাকায় বিক্রি করলে শতকরা লাভ কত?",
            steps = listOf(
                "লাভ = ${bn(sell)} - ${bn(cost)} = ${bn(profit)} টাকা",
                "লাভ % = (${bn(profit)} / ${bn(cost)}) × ১০০ = ${fmt(pct)}%"
            ),
            answer = "${fmt(pct)}%",
            numericAnswer = pct
        )
    }

    private fun samePriceLoss(rng: Random): MathPracticeProblem {
        val x = listOf(10, 20, 30).random(rng)
        val loss = (x / 10.0).pow(2)
        return MathPracticeProblem(
            question = "দুটি একই দামের জিনিস একই টাকায় বিক্রি করা হলো; একটিতে ${bn(x)}% লাভ ও অন্যটিতে ${bn(x)}% ক্ষতি হলো। মোটের উপর শতকরা কত ক্ষতি হবে?",
            steps = listOf(
                "সূত্র: ক্ষতি % = (x / ১০)²",
                "= (${bn(x)} / ১০)² = ${fmt(loss)}%"
            ),
            answer = "${fmt(loss)}%",
            numericAnswer = loss
        )
    }

    private fun itemsProfit(rng: Random): MathPracticeProblem {
        val n = rng.nextInt(4, 13)
        val k = rng.nextInt(1, n)
        val m = n - k
        val pct = k * 100.0 / m
        return MathPracticeProblem(
            question = "কোনো দ্রব্য টাকায় ${bn(n)}টি কিনে ${bn(m)}টি বিক্রি করলে শতকরা লাভ কত?",
            steps = listOf(
                "সূত্র: লাভ % = (কিনা - বিক্রি) / বিক্রি × ১০০",
                "= (${bn(n)} - ${bn(m)}) / ${bn(m)} × ১০০ = ${bn(k)}/${bn(m)} × ১০০",
                "= ${fmt(pct)}%"
            ),
            answer = "${fmt(pct)}%",
            numericAnswer = pct
        )
    }

    private fun squareExpansion(rng: Random): MathPracticeProblem {
        val a = rng.nextInt(2, 9)
        val b = rng.nextInt(2, 9)
        val a2 = a * a
        val ab2 = 2 * a * b
        val b2 = b * b
        return MathPracticeProblem(
            question = "(${bn(a)}x + ${bn(b)}y)² এর মান নির্ণয় করুন।",
            steps = listOf(
                "(${bn(a)}x + ${bn(b)}y)² = (${bn(a)}x)² + ২(${bn(a)}x)(${bn(b)}y) + (${bn(b)}y)²",
                "= ${bn(a2)}x² + ${bn(ab2)}xy + ${bn(b2)}y²"
            ),
            answer = "${bn(a2)}x² + ${bn(ab2)}xy + ${bn(b2)}y²",
            numericAnswer = null,
            answerHint = "বর্গ সূত্র: (a+b)² = a² + ২ab + b²"
        )
    }

    private fun menDaysWork(rng: Random): MathPracticeProblem {
        val men1 = rng.nextInt(3, 11)
        val days1 = rng.nextInt(5, 21)
        val total = men1 * days1
        val candidates = divisorsOf(total).filter { it < men1 }
        val men2 = if (candidates.isNotEmpty()) candidates.random(rng) else men1
        val days2 = total / men2
        return MathPracticeProblem(
            question = "${bn(men1)} জন লোক একটি কাজ ${bn(days1)} দিনে করলে, ${bn(men2)} জন লোকের কত দিন লাগবে?",
            steps = listOf(
                "সূত্র: M₁ × D₁ = M₂ × D₂",
                "${bn(men1)} × ${bn(days1)} = ${bn(men2)} × D₂",
                "D₂ = (${bn(men1)} × ${bn(days1)}) / ${bn(men2)} = ${bn(days2)} দিন"
            ),
            answer = "${bn(days2)} দিন",
            numericAnswer = days2.toDouble()
        )
    }

    private fun menNeeded(rng: Random): MathPracticeProblem {
        val men1 = rng.nextInt(4, 16)
        val days1 = rng.nextInt(6, 21)
        val total = men1 * days1
        val candidates = divisorsOf(total).filter { it in 2..(men1 + 15) && it != men1 }
        val men2 = if (candidates.isNotEmpty()) candidates.random(rng) else men1 * 2
        val days2 = total / men2
        return MathPracticeProblem(
            question = "${bn(men1)} জন লোক একটি কাজ ${bn(days1)} দিনে করে। কাজটি ${bn(days2)} দিনে করতে কতজন লোক লাগবে?",
            steps = listOf(
                "সূত্র: M₁ × D₁ = M₂ × D₂",
                "M₂ = (${bn(men1)} × ${bn(days1)}) / ${bn(days2)}",
                "M₂ = ${bn(total)} / ${bn(days2)} = ${bn(men2)} জন"
            ),
            answer = "${bn(men2)} জন",
            numericAnswer = men2.toDouble()
        )
    }

    private fun combinedWork(rng: Random): MathPracticeProblem {
        val a = rng.nextInt(10, 31)
        val b = rng.nextInt(10, 31)
        val combined = (a * b) / (a + b).toDouble()
        return MathPracticeProblem(
            question = "ক একটি কাজ ${bn(a)} দিনে ও খ ${bn(b)} দিনে করতে পারে। একত্রে কত দিনে করবে?",
            steps = listOf(
                "সময় = (A × B) / (A + B)",
                "= (${bn(a)} × ${bn(b)}) / (${bn(a)} + ${bn(b)}) = ${bn(a * b)} / ${bn(a + b)}",
                "= ${fmt(combined)} দিন"
            ),
            answer = "${fmt(combined)} দিন",
            numericAnswer = combined,
            tolerance = 0.05
        )
    }

    private fun alternateDaysWork(rng: Random): MathPracticeProblem {
        val pairs = listOf(3 to 6, 6 to 12, 10 to 15, 8 to 24, 12 to 24, 20 to 30)
        val (a, b) = pairs.random(rng)
        val days = (a * b) / (a + b) * 2
        return MathPracticeProblem(
            question = "ক একটি কাজ ${bn(a)} দিনে ও খ ${bn(b)} দিনে করতে পারে। তারা পালা করে একদিন অন্তর কাজ করলে (ক দিয়ে শুরু) কাজটি কত দিনে শেষ হবে?",
            steps = listOf(
                "২ দিনের কাজ = ১/${bn(a)} + ১/${bn(b)} = ${bn(a + b)}/${bn(a * b)}",
                "সম্পূর্ণ কাজে এমন জোড়া = ${bn(a * b)} / ${bn(a + b)} = ${bn(days / 2)}টি",
                "মোট সময় = ${bn(days / 2)} × ২ = ${bn(days)} দিন"
            ),
            answer = "${bn(days)} দিন",
            numericAnswer = days.toDouble()
        )
    }

    private fun compoundInterest(rng: Random): MathPracticeProblem {
        val principal = rng.nextInt(10, 51) * 100
        val rate = listOf(5, 8, 10, 12, 15).random(rng)
        val years = rng.nextInt(2, 4)
        val amount = principal * (1 + rate / 100.0).pow(years)
        return MathPracticeProblem(
            question = "${bn(rate)}% হারে ${bn(principal)} টাকার ${bn(years)} বছরের সমূল চক্রবৃদ্ধি কত?",
            steps = listOf(
                "C = P(১ + r/১০০)ⁿ",
                "C = ${bn(principal)} × (১ + ${bn(rate)}/১০০)^${bn(years)}",
                "C = ${bn(principal)} × ${fmt((1 + rate / 100.0).pow(years), 4)} = ${fmt(amount)} টাকা"
            ),
            answer = "${fmt(amount)} টাকা",
            numericAnswer = amount,
            tolerance = 1.0
        )
    }

    private fun simpleInterest(rng: Random): MathPracticeProblem {
        val principal = rng.nextInt(5, 31) * 100
        val rate = listOf(5, 8, 10, 12).random(rng)
        val years = rng.nextInt(2, 6)
        val interest = principal * years * rate / 100.0
        return MathPracticeProblem(
            question = "${bn(principal)} টাকার ${bn(years)} বছরের ${bn(rate)}% হারে সরল সুদ কত?",
            steps = listOf(
                "I = Pnr / ১০০",
                "I = ${bn(principal)} × ${bn(years)} × ${bn(rate)} / ১০০ = ${fmt(interest)} টাকা"
            ),
            answer = "${fmt(interest)} টাকা",
            numericAnswer = interest
        )
    }

    private fun doubleTimeSimple(rng: Random): MathPracticeProblem {
        val rate = listOf(4, 5, 8, 10, 20, 25).random(rng)
        val years = 100 / rate
        return MathPracticeProblem(
            question = "সরল মুনাফায় ${bn(rate)}% হারে কত বছরে আসল দ্বিগুণ হবে?",
            steps = listOf(
                "দ্বিগুণ হতে সুদ = আসলের ১০০%",
                "সময় = ১০০ / হার",
                "= ১০০ / ${bn(rate)} = ${bn(years)} বছর"
            ),
            answer = "${bn(years)} বছর",
            numericAnswer = years.toDouble()
        )
    }

    private fun principalFromInterest(rng: Random): MathPracticeProblem {
        val p = rng.nextInt(5, 51) * 100
        val rate = listOf(5, 8, 10, 12, 15).random(rng)
        val years = rng.nextInt(2, 6)
        val interest = p * rate * years / 100.0
        return MathPracticeProblem(
            question = "${bn(years)} বছরে ${bn(rate)}% হারে সরল সুদ ${fmt(interest)} টাকা হলে আসল কত ছিল?",
            steps = listOf(
                "সূত্র: আসল = (সুদ × ১০০) / (সময় × হার)",
                "= (${fmt(interest)} × ১০০) / (${bn(years)} × ${bn(rate)})",
                "= ${bn(p)} টাকা"
            ),
            answer = "${bn(p)} টাকা",
            numericAnswer = p.toDouble()
        )
    }

    private fun rateFromInterest(rng: Random): MathPracticeProblem {
        val p = rng.nextInt(5, 51) * 100
        val rate = listOf(5, 8, 10, 12, 15).random(rng)
        val years = rng.nextInt(2, 6)
        val interest = p * rate * years / 100.0
        return MathPracticeProblem(
            question = "${bn(p)} টাকার ${bn(years)} বছরে সরল সুদ ${fmt(interest)} টাকা হলে সুদের হার কত?",
            steps = listOf(
                "সূত্র: হার = (সুদ × ১০০) / (আসল × সময়)",
                "= (${fmt(interest)} × ১০০) / (${bn(p)} × ${bn(years)})",
                "= ${bn(rate)}%"
            ),
            answer = "${bn(rate)}%",
            numericAnswer = rate.toDouble()
        )
    }

    private fun trainCrossingPole(rng: Random): MathPracticeProblem {
        val length = rng.nextInt(10, 31) * 10
        val speedKmh = listOf(36, 54, 72, 90).random(rng)
        val speedMs = speedKmh * 5.0 / 18.0
        val time = length / speedMs
        return MathPracticeProblem(
            question = "${bn(length)} মি. লম্বা ট্রেন ${bn(speedKmh)} কিমি/ঘণ্টা বেগে একটি খুঁটি অতিক্রম করতে কত সেকেন্ড লাগবে?",
            steps = listOf(
                "গতি (মি/সে) = ${bn(speedKmh)} × ৫/১৮ = ${fmt(speedMs)} মি/সে",
                "সময় = ${bn(length)} / ${fmt(speedMs)} = ${fmt(time)} সেকেন্ড"
            ),
            answer = "${fmt(time)} সেকেন্ড",
            numericAnswer = time,
            tolerance = 0.5
        )
    }

    private fun oppositeTrains(rng: Random): MathPracticeProblem {
        val v1 = rng.nextInt(4, 13) * 10
        val v2 = rng.nextInt(3, 9) * 10
        return MathPracticeProblem(
            question = "দুটি ট্রেন ${bn(v1)} ও ${bn(v2)} কিমি/ঘণ্টা বেগে পরস্পরের বিপরীত দিকে আসছে। তাদের আপেক্ষিক গতি কত?",
            steps = listOf(
                "বিপরীত দিকে গেলে আপেক্ষিক গতি = গতি ১ + গতি ২",
                "= ${bn(v1)} + ${bn(v2)} = ${bn(v1 + v2)} কিমি/ঘণ্টা"
            ),
            answer = "${bn(v1 + v2)} কিমি/ঘণ্টা",
            numericAnswer = (v1 + v2).toDouble()
        )
    }

    private fun sameDirectionTrains(rng: Random): MathPracticeProblem {
        val v1 = rng.nextInt(8, 13) * 10
        val v2 = rng.nextInt(3, 8) * 10
        return MathPracticeProblem(
            question = "দুটি ট্রেন ${bn(v1)} ও ${bn(v2)} কিমি/ঘণ্টা বেগে একই দিকে যাচ্ছে। তাদের আপেক্ষিক গতি কত?",
            steps = listOf(
                "একই দিকে গেলে আপেক্ষিক গতি = গতি ১ - গতি ২",
                "= ${bn(v1)} - ${bn(v2)} = ${bn(v1 - v2)} কিমি/ঘণ্টা"
            ),
            answer = "${bn(v1 - v2)} কিমি/ঘণ্টা",
            numericAnswer = (v1 - v2).toDouble()
        )
    }

    private fun averageSpeedHarmonic(rng: Random): MathPracticeProblem {
        val x = rng.nextInt(6, 26)
        val y = rng.nextInt(x + 3, 61)
        val avg = 2.0 * x * y / (x + y)
        return MathPracticeProblem(
            question = "এক ব্যক্তি যাত্রাপথে ${bn(x)} কিমি/ঘণ্টা বেগে গিয়ে ফেরার পথে ${bn(y)} কিমি/ঘণ্টা বেগে ফিরলে তার গড় গতি কত?",
            steps = listOf(
                "গড় গতি = (২ × x × y) / (x + y)",
                "= (২ × ${bn(x)} × ${bn(y)}) / (${bn(x)} + ${bn(y)})",
                "= ${bn(2 * x * y)} / ${bn(x + y)} = ${fmt(avg)} কিমি/ঘণ্টা"
            ),
            answer = "${fmt(avg)} কিমি/ঘণ্টা",
            numericAnswer = avg
        )
    }

    private fun boatStreamSpeed(rng: Random): MathPracticeProblem {
        val downstream = rng.nextInt(8, 21)
        val upstream = rng.nextInt(4, downstream)
        val boatSpeed = (downstream + upstream) / 2.0
        return MathPracticeProblem(
            question = "নৌকার স্রোত-অনুকূলে বেগ ${bn(downstream)} কিমি/ঘণ্টা, প্রতিকূলে ${bn(upstream)} কিমি/ঘণ্টা। নৌকার বেগ কত?",
            steps = listOf(
                "নৌকার বেগ = (অনুকূল + প্রতিকূল) / ২",
                "= (${bn(downstream)} + ${bn(upstream)}) / ২ = ${fmt(boatSpeed)} কিমি/ঘণ্টা"
            ),
            answer = "${fmt(boatSpeed)} কিমি/ঘণ্টা",
            numericAnswer = boatSpeed
        )
    }

    private fun boatStillSpeed(rng: Random): MathPracticeProblem {
        val downstream = rng.nextInt(10, 25)
        val upstream = rng.nextInt(4, downstream - 1)
        val still = (downstream + upstream) / 2.0
        return MathPracticeProblem(
            question = "স্থির পানিতে নৌকার বেগ নির্ণয় করুন — স্রোত-অনুকূলে ${bn(downstream)} কিমি/ঘণ্টা ও প্রতিকূলে ${bn(upstream)} কিমি/ঘণ্টা।",
            steps = listOf(
                "স্থির পানিতে বেগ = (অনুকূল + প্রতিকূল) / ২",
                "= (${bn(downstream)} + ${bn(upstream)}) / ২ = ${fmt(still)} কিমি/ঘণ্টা"
            ),
            answer = "${fmt(still)} কিমি/ঘণ্টা",
            numericAnswer = still
        )
    }

    private fun streamSpeed(rng: Random): MathPracticeProblem {
        val downstream = rng.nextInt(10, 25)
        val upstream = rng.nextInt(4, downstream - 1)
        val stream = (downstream - upstream) / 2.0
        return MathPracticeProblem(
            question = "নৌকা স্রোত-অনুকূলে ${bn(downstream)} কিমি/ঘণ্টা ও প্রতিকূলে ${bn(upstream)} কিমি/ঘণ্টা বেগে চললে স্রোতের বেগ কত?",
            steps = listOf(
                "স্রোতের বেগ = (অনুকূল - প্রতিকূল) / ২",
                "= (${bn(downstream)} - ${bn(upstream)}) / ২ = ${fmt(stream)} কিমি/ঘণ্টা"
            ),
            answer = "${fmt(stream)} কিমি/ঘণ্টা",
            numericAnswer = stream
        )
    }

    private fun boatDistanceFormula(rng: Random): MathPracticeProblem {
        val u = rng.nextInt(6, 13)
        val v = rng.nextInt(2, u - 1)
        val t = rng.nextInt(2, 7)
        val d = (u * u - v * v) * t / (2.0 * u)
        return MathPracticeProblem(
            question = "স্থির পানিতে নৌকার বেগ ${bn(u)} কিমি/ঘণ্টা ও স্রোতের বেগ ${bn(v)} কিমি/ঘণ্টা। একই পথ গিয়ে ফিরতে মোট ${bn(t)} ঘণ্টা লাগলে পথের দৈর্ঘ্য কত?",
            steps = listOf(
                "সূত্র: দূরত্ব = (u² - v²) × t / ২u",
                "= (${bn(u * u)} - ${bn(v * v)}) × ${bn(t)} / (২ × ${bn(u)})",
                "= ${fmt(d)} কিমি"
            ),
            answer = "${fmt(d)} কিমি",
            numericAnswer = d,
            tolerance = 0.5
        )
    }

    private fun monkeyClimb(rng: Random): MathPracticeProblem {
        val u = rng.nextInt(3, 9)
        val d = rng.nextInt(1, u)
        val k = rng.nextInt(3, 13)
        val height = u + k * (u - d)
        val time = 2 * k + 1
        return MathPracticeProblem(
            question = "একটি বানর ${bn(height)} মিটার লম্বা খুঁটিতে প্রতি মিনিটে ${bn(u)} মিটার ওঠে এবং পরের মিনিটে ${bn(d)} মিটার পিছলে নামে। চূড়ায় উঠতে কত মিনিট লাগবে?",
            steps = listOf(
                "২ মিনিটে নেট ওঠে = ${bn(u)} - ${bn(d)} = ${bn(u - d)} মিটার",
                "শেষ মিনিটে ${bn(u)} মিটার উঠেই চূড়ায় পৌঁছাবে, তাই দরকার = ${bn(height)} - ${bn(u)} = ${bn(height - u)} মিটার",
                "জোড়া সংখ্যা = ${bn(height - u)} / ${bn(u - d)} = ${bn(k)}, মোট সময় = ${bn(k)} × ২ + ১ = ${bn(time)} মিনিট"
            ),
            answer = "${bn(time)} মিনিট",
            numericAnswer = time.toDouble()
        )
    }

    private fun wheelDistance(rng: Random): MathPracticeProblem {
        val circumference = rng.nextInt(1, 5)
        val rotations = rng.nextInt(1, 7) * 50
        val distance = circumference * rotations
        return MathPracticeProblem(
            question = "একটি চাকার পরিধি ${bn(circumference)} মিটার। চাকাটি ${bn(rotations)} বার ঘুরলে কত দূরত্ব অতিক্রম করবে?",
            steps = listOf(
                "সূত্র: দূরত্ব = পরিধি × ঘূর্ণন সংখ্যা",
                "= ${bn(circumference)} × ${bn(rotations)} = ${bn(distance)} মিটার"
            ),
            answer = "${bn(distance)} মিটার",
            numericAnswer = distance.toDouble()
        )
    }

    // ------------------------------------------------------------------
    // শতকরা ও জনসংখ্যা
    // ------------------------------------------------------------------

    private fun populationGrowth(rng: Random): MathPracticeProblem {
        val pop = rng.nextInt(5, 21) * 1000
        val rate = listOf(5, 10, 15).random(rng)
        val years = rng.nextInt(2, 4)
        val newPop = pop * (1 + rate / 100.0).pow(years)
        return MathPracticeProblem(
            question = "জনসংখ্যা ${bn(pop)}, বৃদ্ধির হার ${bn(rate)}%। ${bn(years)} বছর পর জনসংখ্যা কত?",
            steps = listOf(
                "P = P₀(১ + R/১০০)ⁿ",
                "= ${bn(pop)} × (১.${if (rate < 10) "০" else ""}${bn(rate)})^${bn(years)} = ${fmt(newPop, 0)} জন"
            ),
            answer = "${fmt(newPop, 0)} জন",
            numericAnswer = newPop,
            tolerance = 5.0
        )
    }

    private fun populationDecline(rng: Random): MathPracticeProblem {
        val pop = rng.nextInt(5, 21) * 1000
        val rate = listOf(5, 10, 15, 20).random(rng)
        val years = rng.nextInt(2, 4)
        val newPop = pop * (1 - rate / 100.0).pow(years)
        return MathPracticeProblem(
            question = "একটি শহরের জনসংখ্যা ${bn(pop)} এবং বার্ষিক হ্রাস ${bn(rate)}%। ${bn(years)} বছর পর জনসংখ্যা কত হবে?",
            steps = listOf(
                "সূত্র: P = P₀(১ - R/১০০)ⁿ",
                "= ${bn(pop)} × (১ - ${bn(rate)}/১০০)^${bn(years)} = ${fmt(newPop, 0)} জন"
            ),
            answer = "${fmt(newPop, 0)} জন",
            numericAnswer = newPop,
            tolerance = 5.0
        )
    }

    private fun successiveDiscount(rng: Random): MathPracticeProblem {
        val d1 = rng.nextInt(5, 21)
        val d2 = rng.nextInt(5, 21)
        val equivalent = d1 + d2 - (d1 * d2) / 100.0
        return MathPracticeProblem(
            question = "${bn(d1)}% ও ${bn(d2)}% এর দুটি ক্রমিক ছাড়ের সমতুল্য ছাড় কত?",
            steps = listOf(
                "সমতুল্য ছাড় = A + B - (A×B)/১০০",
                "= ${bn(d1)} + ${bn(d2)} - (${bn(d1)}×${bn(d2)})/১০০ = ${fmt(equivalent)}%"
            ),
            answer = "${fmt(equivalent)}%",
            numericAnswer = equivalent
        )
    }

    private fun rectangleAreaChange(rng: Random): MathPracticeProblem {
        val a = rng.nextInt(5, 21)
        val b = -rng.nextInt(5, 21)
        val change = a + b + (a * b) / 100.0
        return MathPracticeProblem(
            question = "আয়তক্ষেত্রের দৈর্ঘ্য ${bn(a)}% বৃদ্ধি ও প্রস্থ ${bn(abs(b))}% ${if (b < 0) "হ্রাস" else "বৃদ্ধি"} করলে ক্ষেত্রফল কত % পরিবর্তন হবে?",
            steps = listOf(
                "পরিবর্তন % = A + B + (AB/১০০)",
                "= ${bn(a)} + (${bn(b)}) + (${bn(a)}×${bn(b)})/১০০ = ${fmt(change)}%"
            ),
            answer = "${fmt(change)}%",
            numericAnswer = change
        )
    }

    private fun percentAreaGrowth(rng: Random, shape: String): MathPracticeProblem {
        val x = rng.nextInt(5, 21)
        val change = 2 * x + x * x / 100.0
        return MathPracticeProblem(
            question = "${shape} ${bn(x)}% বৃদ্ধি করলে ক্ষেত্রফল শতকরা কত বৃদ্ধি পাবে?",
            steps = listOf(
                "সূত্র: ক্ষেত্রফল বৃদ্ধি % = ২x + x²/১০০",
                "= ২ × ${bn(x)} + ${bn(x * x)}/১০০ = ${fmt(change)}%"
            ),
            answer = "${fmt(change)}%",
            numericAnswer = change
        )
    }

    private fun goldPurity(rng: Random): MathPracticeProblem {
        val carat = listOf(12, 14, 18, 21, 22).random(rng)
        val purity = carat * 100.0 / 24
        return MathPracticeProblem(
            question = "${bn(carat)} ক্যারেট সোনায় শতকরা কতটুকু খাঁটি সোনা আছে?",
            steps = listOf(
                "সূত্র: বিশুদ্ধতা % = (ক্যারেট / ২৪) × ১০০",
                "= (${bn(carat)} / ২৪) × ১০০ = ${fmt(purity)}%"
            ),
            answer = "${fmt(purity)}%",
            numericAnswer = purity
        )
    }

    private fun temperatureConvert(rng: Random): MathPracticeProblem {
        val c = listOf(0, 10, 20, 25, 30, 37, 40, 100).random(rng)
        val f = 9.0 * c / 5 + 32
        return MathPracticeProblem(
            question = "${bn(c)}° সেলসিয়াস সমান কত ডিগ্রি ফারেনহাইট?",
            steps = listOf(
                "সূত্র: C/৫ = (F - ৩২)/৯",
                "F = (৯ × ${bn(c)})/৫ + ৩২",
                "= ${fmt(9.0 * c / 5)} + ৩২ = ${fmt(f)}°F"
            ),
            answer = "${fmt(f)}°F",
            numericAnswer = f,
            tolerance = 0.5
        )
    }

    private fun passFailVenn(rng: Random): MathPracticeProblem {
        val failA = rng.nextInt(10, 31)
        val failB = rng.nextInt(10, 31)
        val failBoth = rng.nextInt(5, minOf(failA, failB))
        val passBoth = 100 - (failA + failB - failBoth)
        return MathPracticeProblem(
            question = "বিষয় ক-তে ফেল ${bn(failA)}%, বিষয় খ-তে ফেল ${bn(failB)}%, উভয় বিষয়ে ফেল ${bn(failBoth)}%। উভয় বিষয়ে পাস কত %?",
            steps = listOf(
                "উভয় পাস = ১০০ - (ফেল ক + ফেল খ - উভয় ফেল)",
                "= ১০০ - (${bn(failA)} + ${bn(failB)} - ${bn(failBoth)}) = ${bn(passBoth)}%"
            ),
            answer = "${bn(passBoth)}%",
            numericAnswer = passBoth.toDouble()
        )
    }

    private fun totalFailVenn(rng: Random): MathPracticeProblem {
        val failA = rng.nextInt(20, 51)
        val failB = rng.nextInt(20, 51)
        val failBoth = rng.nextInt(5, minOf(failA, failB))
        val totalFail = failA + failB - failBoth
        return MathPracticeProblem(
            question = "বিষয় ক-তে ফেল ${bn(failA)}%, বিষয় খ-তে ফেল ${bn(failB)}%, উভয় বিষয়ে ফেল ${bn(failBoth)}%। মোট কত % পরীক্ষার্থী ফেল করেছে?",
            steps = listOf(
                "সূত্র: মোট ফেল = ফেল ক + ফেল খ - উভয় ফেল",
                "= ${bn(failA)} + ${bn(failB)} - ${bn(failBoth)} = ${bn(totalFail)}%"
            ),
            answer = "${bn(totalFail)}%",
            numericAnswer = totalFail.toDouble()
        )
    }

    private fun onlyOneSubjectPass(rng: Random): MathPracticeProblem {
        val passMath = rng.nextInt(50, 91)
        val passEng = rng.nextInt(40, 91)
        val both = rng.nextInt(30, minOf(passMath, passEng))
        val onlyMath = passMath - both
        return MathPracticeProblem(
            question = "গণিতে পাশ ${bn(passMath)}%, ইংরেজিতে পাশ ${bn(passEng)}% এবং উভয় বিষয়ে পাশ ${bn(both)}%। শুধু গণিতে পাশ কত %?",
            steps = listOf(
                "শুধু গণিত = গণিতে পাশ - উভয় বিষয়ে পাশ",
                "= ${bn(passMath)} - ${bn(both)} = ${bn(onlyMath)}%"
            ),
            answer = "${bn(onlyMath)}%",
            numericAnswer = onlyMath.toDouble()
        )
    }

    private fun setUnion(rng: Random): MathPracticeProblem {
        val a = rng.nextInt(10, 31)
        val b = rng.nextInt(10, 31)
        val both = rng.nextInt(3, minOf(a, b))
        val union = a + b - both
        return MathPracticeProblem(
            question = "A সেটে ${bn(a)}টি, B সেটে ${bn(b)}টি উপাদান এবং n(A∩B) = ${bn(both)} হলে n(A∪B) কত?",
            steps = listOf(
                "সূত্র: n(A∪B) = n(A) + n(B) - n(A∩B)",
                "= ${bn(a)} + ${bn(b)} - ${bn(both)} = ${bn(union)}"
            ),
            answer = bn(union),
            numericAnswer = union.toDouble()
        )
    }

    private fun ageProblem(rng: Random): MathPracticeProblem {
        val father = rng.nextInt(30, 51)
        val son = rng.nextInt(5, 16)
        val yearsAgo = rng.nextInt(3, son)
        val ratioNum = father - yearsAgo
        val ratioDen = son - yearsAgo
        return MathPracticeProblem(
            question = "পিতার বয়স ${bn(father)} বছর, পুত্রের ${bn(son)} বছর। ${bn(yearsAgo)} বছর আগে বয়সের অনুপাত কত?",
            steps = listOf(
                "পিতা = ${bn(father)} - ${bn(yearsAgo)} = ${bn(ratioNum)}",
                "পুত্র = ${bn(son)} - ${bn(yearsAgo)} = ${bn(ratioDen)}",
                "অনুপাত = ${bn(ratioNum)} : ${bn(ratioDen)}"
            ),
            answer = "${bn(ratioNum)} : ${bn(ratioDen)}",
            numericAnswer = null,
            answerHint = "অনুপাত লিখুন"
        )
    }

    private fun mixtureRatio(rng: Random): MathPracticeProblem {
        val c1 = rng.nextInt(20, 41)
        val c2 = rng.nextInt(60, 91)
        val ratio1 = c2 - 50
        val ratio2 = 50 - c1
        val g = gcd(ratio1, ratio2)
        return MathPracticeProblem(
            question = "দুধ ${bn(c1)}% ও ${bn(c2)}% চর্বিযুক্ত। ৫০% চর্বির মিশ্রণের অনুপাত কত?",
            steps = listOf(
                "অনুপাত = (${bn(c2)}-৫০) : (৫০-${bn(c1)})",
                "= ${bn(ratio1)} : ${bn(ratio2)} = ${bn(ratio1 / g)} : ${bn(ratio2 / g)}"
            ),
            answer = "${bn(ratio1 / g)} : ${bn(ratio2 / g)}",
            numericAnswer = null,
            answerHint = "অনুপাত লিখুন, যেমন ২ : ৩"
        )
    }

    private fun alligationRatio(rng: Random): MathPracticeProblem {
        val p1 = rng.nextInt(10, 31)
        val p2 = rng.nextInt(50, 81)
        val mean = rng.nextInt(p1 + 5, p2 - 4)
        val r1 = p2 - mean
        val r2 = mean - p1
        val g = gcd(r1, r2)
        return MathPracticeProblem(
            question = "${bn(p1)} টাকা/কেজি ও ${bn(p2)} টাকা/কেজি দরের চাল মিশ্রিত করে ${bn(mean)} টাকা/কেজি দরে বিক্রি করতে চাইলে দুই ধরনের চালের অনুপাত কত হবে?",
            steps = listOf(
                "সস্তা : দামি = (দামি দর - গড়) : (গড় - সস্তা দর)",
                "= (${bn(p2)} - ${bn(mean)}) : (${bn(mean)} - ${bn(p1)})",
                "= ${bn(r1)} : ${bn(r2)} = ${bn(r1 / g)} : ${bn(r2 / g)}"
            ),
            answer = "${bn(r1 / g)} : ${bn(r2 / g)}",
            numericAnswer = null,
            answerHint = "অনুপাত লিখুন, যেমন ২ : ৩"
        )
    }

    private fun headLegs(rng: Random): MathPracticeProblem {
        val chickens = rng.nextInt(10, 31)
        val cows = rng.nextInt(5, 16)
        val heads = chickens + cows
        val legs = chickens * 2 + cows * 4
        return MathPracticeProblem(
            question = "মাথা ${bn(heads)}টি ও পা ${bn(legs)}টি। মোরগ ও গরু কতটি?",
            steps = listOf(
                "ধরি মোরগ x, গরু y → x + y = ${bn(heads)}, ২x + ৪y = ${bn(legs)}",
                "সমাধান: মোরগ = ${bn(chickens)}টি, গরু = ${bn(cows)}টি"
            ),
            answer = "মোরগ ${bn(chickens)}টি, গরু ${bn(cows)}টি",
            numericAnswer = chickens.toDouble(),
            answerHint = "মোরগের সংখ্যা লিখুন"
        )
    }

    private fun pipeCistern(rng: Random): MathPracticeProblem {
        val fill = rng.nextInt(6, 16)
        // Empty pipe must be strictly slower (bigger hours) than the fill pipe,
        // otherwise empty - fill can be 0 and the cistern never fills.
        val empty = rng.nextInt(fill + 2, fill + 13)
        val net = (fill * empty) / (empty - fill)
        return MathPracticeProblem(
            question = "একটি পাইপ ${bn(fill)} ঘণ্টায় পূর্ণ করে, অন্যটি ${bn(empty)} ঘণ্টায় খালি করে। উভয় খোলা থাকলে পূর্ণ হতে কত ঘণ্টা?",
            steps = listOf(
                "নেট = (A × B) / (B - A)",
                "= (${bn(fill)} × ${bn(empty)}) / (${bn(empty)} - ${bn(fill)}) = ${fmt(net.toDouble())} ঘণ্টা"
            ),
            answer = "${fmt(net.toDouble())} ঘণ্টা",
            numericAnswer = net.toDouble(),
            tolerance = 0.5
        )
    }

    // ------------------------------------------------------------------
    // জ্যামিতি ও পরিমিতি
    // ------------------------------------------------------------------

    private fun triangleArea(rng: Random): MathPracticeProblem {
        val base = rng.nextInt(4, 21)
        val height = rng.nextInt(3, 16)
        val area = 0.5 * base * height
        return MathPracticeProblem(
            question = "একটি ত্রিভুজের ভূমি ${bn(base)} সেমি ও উচ্চতা ${bn(height)} সেমি হলে ক্ষেত্রফল কত?",
            steps = listOf(
                "ক্ষেত্রফল = ½ × ভূমি × উচ্চতা",
                "= ½ × ${bn(base)} × ${bn(height)} = ${fmt(area)} বর্গ সেমি"
            ),
            answer = "${fmt(area)} বর্গ সেমি",
            numericAnswer = area
        )
    }

    private fun rectanglePerimeter(rng: Random): MathPracticeProblem {
        val l = rng.nextInt(5, 31)
        val w = rng.nextInt(3, 21)
        val perimeter = 2 * (l + w)
        return MathPracticeProblem(
            question = "একটি আয়তক্ষেত্রের দৈর্ঘ্য ${bn(l)} মিটার ও প্রস্থ ${bn(w)} মিটার হলে পরিসীমা কত?",
            steps = listOf(
                "পরিসীমা = ২(দৈর্ঘ্য + প্রস্থ)",
                "= ২(${bn(l)} + ${bn(w)}) = ${bn(perimeter)} মিটার"
            ),
            answer = "${bn(perimeter)} মিটার",
            numericAnswer = perimeter.toDouble()
        )
    }

    private fun squareDiagonal(rng: Random): MathPracticeProblem {
        val side = rng.nextInt(4, 21)
        val diagonal = side * sqrt(2.0)
        return MathPracticeProblem(
            question = "একটি বর্গক্ষেত্রের বাহু ${bn(side)} সেমি হলে কর্ণ কত? (√২ ≈ ১.৪১৪)",
            steps = listOf(
                "কর্ণ = √২ × বাহু",
                "= ১.৪১৪ × ${bn(side)} ≈ ${fmt(diagonal)} সেমি"
            ),
            answer = "${fmt(diagonal)} সেমি",
            numericAnswer = diagonal,
            tolerance = 0.2
        )
    }

    private fun cubeDiagonal(rng: Random): MathPracticeProblem {
        val side = rng.nextInt(3, 13)
        val diagonal = side * sqrt(3.0)
        return MathPracticeProblem(
            question = "বাহু ${bn(side)} সেমি বিশিষ্ট ঘনকের কর্ণ কত? (√৩ ≈ ১.৭৩২)",
            steps = listOf(
                "কর্ণ = a√৩",
                "= ${bn(side)} × ১.৭৩২ ≈ ${fmt(diagonal)} সেমি"
            ),
            answer = "${fmt(diagonal)} সেমি",
            numericAnswer = diagonal,
            tolerance = 0.3
        )
    }

    private fun cuboidDiagonal(rng: Random): MathPracticeProblem {
        val quads = listOf(
            listOf(1, 2, 2, 3), listOf(2, 3, 6, 7), listOf(1, 4, 8, 9), listOf(4, 4, 7, 9),
            listOf(2, 6, 9, 11), listOf(6, 6, 7, 11), listOf(3, 4, 12, 13), listOf(2, 5, 14, 15)
        )
        val (a, b, c, d) = quads.random(rng)
        return MathPracticeProblem(
            question = "দৈর্ঘ্য ${bn(a)}, প্রস্থ ${bn(b)} ও উচ্চতা ${bn(c)} বিশিষ্ট ঘনবস্তুর কর্ণের দৈর্ঘ্য কত?",
            steps = listOf(
                "কর্ণ = √(a² + b² + c²)",
                "= √(${bn(a * a)} + ${bn(b * b)} + ${bn(c * c)}) = √${bn(a * a + b * b + c * c)}",
                "= ${bn(d)}"
            ),
            answer = "${bn(d)}",
            numericAnswer = d.toDouble()
        )
    }

    private fun circleCircumference(rng: Random): MathPracticeProblem {
        val r = listOf(7, 14, 21, 28, 35, 42).random(rng)
        val c = 44.0 * r / 7
        return MathPracticeProblem(
            question = "${bn(r)} সেমি ব্যাসার্ধের বৃত্তের পরিধি কত? (π = ২২/৭)",
            steps = listOf(
                "পরিধি = ২πr",
                "= ২ × (২২/৭) × ${bn(r)} = ${fmt(c)} সেমি"
            ),
            answer = "${fmt(c)} সেমি",
            numericAnswer = c
        )
    }

    private fun circleArea(rng: Random): MathPracticeProblem {
        val r = listOf(7, 14, 21, 28, 35, 42).random(rng)
        val area = 22.0 / 7 * r * r
        return MathPracticeProblem(
            question = "${bn(r)} সেমি ব্যাসার্ধের বৃত্তের ক্ষেত্রফল কত? (π = ২২/৭)",
            steps = listOf(
                "ক্ষেত্রফল = πr²",
                "= (২২/৭) × ${bn(r)}² = ${fmt(area)} বর্গ সেমি"
            ),
            answer = "${fmt(area)} বর্গ সেমি",
            numericAnswer = area
        )
    }

    private fun sectorArea(rng: Random): MathPracticeProblem {
        val theta = listOf(45, 90, 120, 180, 270).random(rng)
        val r = listOf(7, 14, 21).random(rng)
        val area = theta / 360.0 * (22.0 / 7) * r * r
        return MathPracticeProblem(
            question = "${bn(r)} সেমি ব্যাসার্ধের বৃত্তে ${bn(theta)}° কোণ উৎপন্ন বৃত্তকলার ক্ষেত্রফল কত? (π = ২২/৭)",
            steps = listOf(
                "ক্ষেত্রফল = (θ/৩৬০) × πr²",
                "= (${bn(theta)}/৩৬০) × (২২/৭) × ${bn(r * r)}",
                "= ${fmt(area)} বর্গ সেমি"
            ),
            answer = "${fmt(area)} বর্গ সেমি",
            numericAnswer = area,
            tolerance = 0.2
        )
    }

    private fun rhombusArea(rng: Random): MathPracticeProblem {
        val d1 = rng.nextInt(3, 13) * 2
        val d2 = rng.nextInt(3, 13) * 2
        val area = d1 * d2 / 2.0
        return MathPracticeProblem(
            question = "রম্বসের কর্ণদ্বয় ${bn(d1)} সেমি ও ${bn(d2)} সেমি হলে ক্ষেত্রফল কত?",
            steps = listOf(
                "ক্ষেত্রফল = ½ × d₁ × d₂",
                "= ½ × ${bn(d1)} × ${bn(d2)} = ${fmt(area)} বর্গ সেমি"
            ),
            answer = "${fmt(area)} বর্গ সেমি",
            numericAnswer = area
        )
    }

    private fun parallelogramArea(rng: Random): MathPracticeProblem {
        val base = rng.nextInt(6, 31)
        val height = rng.nextInt(4, 26)
        val area = base * height
        return MathPracticeProblem(
            question = "সামান্তরিকের ভূমি ${bn(base)} সেমি ও উচ্চতা ${bn(height)} সেমি হলে ক্ষেত্রফল কত?",
            steps = listOf(
                "ক্ষেত্রফল = ভূমি × উচ্চতা",
                "= ${bn(base)} × ${bn(height)} = ${bn(area)} বর্গ সেমি"
            ),
            answer = "${bn(area)} বর্গ সেমি",
            numericAnswer = area.toDouble()
        )
    }

    private fun trapezoidArea(rng: Random): MathPracticeProblem {
        val a = rng.nextInt(6, 21) * 2
        val b = rng.nextInt(2, 16) * 2
        val h = rng.nextInt(4, 21)
        val area = (a + b) / 2.0 * h
        return MathPracticeProblem(
            question = "ট্রাপিজিয়ামের সমান্তরাল বাহুদ্বয় ${bn(a)} সেমি ও ${bn(b)} সেমি, উচ্চতা ${bn(h)} সেমি হলে ক্ষেত্রফল কত?",
            steps = listOf(
                "ক্ষেত্রফল = ½ × (a + b) × h",
                "= ½ × (${bn(a)} + ${bn(b)}) × ${bn(h)}",
                "= ${fmt(area)} বর্গ সেমি"
            ),
            answer = "${fmt(area)} বর্গ সেমি",
            numericAnswer = area
        )
    }

    private fun pyramidVolume(rng: Random): MathPracticeProblem {
        val k = rng.nextInt(10, 41)
        val baseArea = 3 * k
        val h = rng.nextInt(4, 21)
        val volume = k * h
        return MathPracticeProblem(
            question = "ভূমির ক্ষেত্রফল ${bn(baseArea)} বর্গমিটার ও উচ্চতা ${bn(h)} মিটার বিশিষ্ট পিরামিডের আয়তন কত?",
            steps = listOf(
                "আয়তন = (১/৩) × ভূমির ক্ষেত্রফল × উচ্চতা",
                "= (১/৩) × ${bn(baseArea)} × ${bn(h)} = ${bn(volume)} ঘনমিটার"
            ),
            answer = "${bn(volume)} ঘনমিটার",
            numericAnswer = volume.toDouble()
        )
    }

    private fun cubeVolume(rng: Random): MathPracticeProblem {
        val a = rng.nextInt(3, 13)
        val volume = a * a * a
        return MathPracticeProblem(
            question = "বাহু ${bn(a)} সেমি বিশিষ্ট ঘনকের আয়তন কত?",
            steps = listOf(
                "আয়তন = a³",
                "= ${bn(a)}³ = ${bn(volume)} ঘন সেমি"
            ),
            answer = "${bn(volume)} ঘন সেমি",
            numericAnswer = volume.toDouble()
        )
    }

    private fun cylinderVolume(rng: Random): MathPracticeProblem {
        val r = listOf(7, 14).random(rng)
        val h = rng.nextInt(5, 21)
        val volume = 22.0 / 7 * r * r * h
        return MathPracticeProblem(
            question = "ব্যাসার্ধ ${bn(r)} সেমি ও উচ্চতা ${bn(h)} সেমি বিশিষ্ট সিলিন্ডারের আয়তন কত? (π = ২২/৭)",
            steps = listOf(
                "আয়তন = πr²h",
                "= (২২/৭) × ${bn(r * r)} × ${bn(h)} = ${fmt(volume)} ঘন সেমি"
            ),
            answer = "${fmt(volume)} ঘন সেমি",
            numericAnswer = volume,
            tolerance = 1.0
        )
    }

    private fun sphereSurface(rng: Random): MathPracticeProblem {
        val r = listOf(7, 14, 21).random(rng)
        val surface = 4 * (22.0 / 7) * r * r
        return MathPracticeProblem(
            question = "${bn(r)} সেমি ব্যাসার্ধের গোলকের পৃষ্ঠতলের ক্ষেত্রফল কত? (π = ২২/৭)",
            steps = listOf(
                "পৃষ্ঠতল = ৪πr²",
                "= ৪ × (২২/৭) × ${bn(r * r)} = ${fmt(surface)} বর্গ সেমি"
            ),
            answer = "${fmt(surface)} বর্গ সেমি",
            numericAnswer = surface
        )
    }

    private fun outerPathArea(rng: Random): MathPracticeProblem {
        val l = rng.nextInt(15, 41)
        val w = rng.nextInt(8, l - 1)
        val p = rng.nextInt(1, 6)
        val area = 2 * p * (l + w + 2 * p)
        return MathPracticeProblem(
            question = "${bn(l)} × ${bn(w)} মিটার বাগানের চারপাশে ${bn(p)} মিটার চওড়া রাস্তা আছে। রাস্তার ক্ষেত্রফল কত?",
            steps = listOf(
                "সূত্র: ক্ষেত্রফল = ২ × বিস্তার × (দৈর্ঘ্য + প্রস্থ + ২ × বিস্তার)",
                "= ২ × ${bn(p)} × (${bn(l)} + ${bn(w)} + ${bn(2 * p)})",
                "= ${bn(area)} বর্গমিটার"
            ),
            answer = "${bn(area)} বর্গমিটার",
            numericAnswer = area.toDouble()
        )
    }

    private fun innerPathArea(rng: Random): MathPracticeProblem {
        val l = rng.nextInt(20, 41)
        val w = rng.nextInt(12, l - 1)
        val p = rng.nextInt(1, 4)
        val area = 2 * p * (l + w - 2 * p)
        return MathPracticeProblem(
            question = "${bn(l)} × ${bn(w)} মিটার বাগানের ভিতরে ঘিরে ${bn(p)} মিটার চওড়া রাস্তা আছে। রাস্তার ক্ষেত্রফল কত?",
            steps = listOf(
                "সূত্র: ক্ষেত্রফল = ২ × বিস্তার × (দৈর্ঘ্য + প্রস্থ - ২ × বিস্তার)",
                "= ২ × ${bn(p)} × (${bn(l)} + ${bn(w)} - ${bn(2 * p)})",
                "= ${bn(area)} বর্গমিটার"
            ),
            answer = "${bn(area)} বর্গমিটার",
            numericAnswer = area.toDouble()
        )
    }

    private fun clockAngle(rng: Random): MathPracticeProblem {
        val hour = rng.nextInt(1, 13)
        val minute = listOf(0, 15, 30, 45).random(rng)
        val raw = abs(30.0 * (hour % 12) - 5.5 * minute)
        val angle = minOf(raw, 360.0 - raw)
        return MathPracticeProblem(
            question = "ঘড়িতে ${bn(hour)}:${padBn(minute)} বাজে। কাঁটা দুটির মধ্যবর্তী কোণ কত?",
            steps = listOf(
                "কোণ = |৩০H - ৫.৫M| (বড় হলে ৩৬০° থেকে বিয়োগ)",
                "= |৩০ × ${bn(hour % 12)} - ৫.৫ × ${bn(minute)}| = ${fmt(raw)}°",
                "মধ্যবর্তী কোণ = ${fmt(angle)}°"
            ),
            answer = "${fmt(angle)}°",
            numericAnswer = angle,
            tolerance = 0.5
        )
    }

    private fun mirrorTime(rng: Random): MathPracticeProblem {
        val hour = rng.nextInt(1, 13)
        val minute = listOf(0, 10, 20, 30, 40, 50).random(rng)
        val mirrorTotal = 720 - (hour % 12) * 60 - minute
        val mh = mirrorTotal / 60
        val mm = mirrorTotal % 60
        return MathPracticeProblem(
            question = "ঘড়িতে ${bn(hour)}:${padBn(minute)} বাজলে আয়নায় ${bn(mh)}:${padBn(mm)} দেখাবে। আয়নার সময়টি সকাল ১২টার পর মোট কত মিনিট?",
            steps = listOf(
                "আয়নার সময় = ১১:৬০ - প্রকৃত সময়",
                "= ১১:৬০ - ${bn(hour)}:${padBn(minute)} = ${bn(mh)}:${padBn(mm)}",
                "মোট মিনিট = ${bn(mh)} × ৬০ + ${bn(mm)} = ${bn(mirrorTotal)} মিনিট"
            ),
            answer = "${bn(mirrorTotal)} মিনিট",
            numericAnswer = mirrorTotal.toDouble()
        )
    }

    private fun calendarDays(rng: Random): MathPracticeProblem {
        val y1 = rng.nextInt(2000, 2021)
        val span = rng.nextInt(3, 9)
        val y2 = y1 + span
        val leaps = (y1 until y2).count { (it % 4 == 0 && it % 100 != 0) || it % 400 == 0 }
        val days = 365 * span + leaps
        return MathPracticeProblem(
            question = "১ জানুয়ারি ${bn(y1)} থেকে ১ জানুয়ারি ${bn(y2)} পর্যন্ত মোট কত দিন অতিবাহিত হয়?",
            steps = listOf(
                "মোট বছর = ${bn(span)}টি; লিপ বছর = ${bn(leaps)}টি (${bn(leaps)}টি লিপ বছর এসেছে)",
                "দিন = ${bn(span)} × ৩৬৫ + ${bn(leaps)}",
                "= ${bn(days)} দিন"
            ),
            answer = "${bn(days)} দিন",
            numericAnswer = days.toDouble()
        )
    }

    // ------------------------------------------------------------------
    // বীজগণিত
    // ------------------------------------------------------------------

    private fun reciprocalSquare(rng: Random): MathPracticeProblem {
        val a = rng.nextInt(2, 10)
        val result = a * a - 2
        return MathPracticeProblem(
            question = "x + ১/x = ${bn(a)} হলে, x² + ১/x² এর মান কত?",
            steps = listOf(
                "x² + ১/x² = a² - ২",
                "= ${bn(a)}² - ২ = ${bn(a * a)} - ২ = ${bn(result)}"
            ),
            answer = bn(result),
            numericAnswer = result.toDouble()
        )
    }

    private fun reciprocalCube(rng: Random): MathPracticeProblem {
        val a = rng.nextInt(2, 8)
        val result = a * a * a - 3 * a
        return MathPracticeProblem(
            question = "x + ১/x = ${bn(a)} হলে, x³ + ১/x³ এর মান কত?",
            steps = listOf(
                "x³ + ১/x³ = a³ - ৩a",
                "= ${bn(a * a * a)} - ৩×${bn(a)} = ${bn(result)}"
            ),
            answer = bn(result),
            numericAnswer = result.toDouble()
        )
    }

    private fun fourAb(rng: Random): MathPracticeProblem {
        val a = rng.nextInt(4, 13)
        val b = rng.nextInt(2, a)
        val s = a + b
        val d = a - b
        val ab = a * b
        return MathPracticeProblem(
            question = "a + b = ${bn(s)} এবং a - b = ${bn(d)} হলে ab এর মান কত?",
            steps = listOf(
                "সূত্র: ৪ab = (a+b)² - (a-b)²",
                "৪ab = ${bn(s * s)} - ${bn(d * d)} = ${bn(4 * ab)}",
                "ab = ${bn(4 * ab)} / ৪ = ${bn(ab)}"
            ),
            answer = bn(ab),
            numericAnswer = ab.toDouble()
        )
    }

    private fun twoA2B2(rng: Random): MathPracticeProblem {
        val a = rng.nextInt(4, 13)
        val b = rng.nextInt(2, a)
        val s = a + b
        val d = a - b
        val sumSq = a * a + b * b
        return MathPracticeProblem(
            question = "a + b = ${bn(s)} এবং a - b = ${bn(d)} হলে a² + b² এর মান কত?",
            steps = listOf(
                "সূত্র: ২(a² + b²) = (a+b)² + (a-b)²",
                "২(a² + b²) = ${bn(s * s)} + ${bn(d * d)} = ${bn(2 * sumSq)}",
                "a² + b² = ${bn(2 * sumSq)} / ২ = ${bn(sumSq)}"
            ),
            answer = bn(sumSq),
            numericAnswer = sumSq.toDouble()
        )
    }

    private fun arithmeticSeriesSum(rng: Random): MathPracticeProblem {
        val n = rng.nextInt(20, 101)
        val sum = n * (n + 1) / 2
        return MathPracticeProblem(
            question = "১ থেকে ${bn(n)} পর্যন্ত সংখ্যার যোগফল কত?",
            steps = listOf(
                "যোগফল = (n/২) × (প্রথম + শেষ)",
                "= (${bn(n)}/২) × (১ + ${bn(n)}) = ${bn(n * (n + 1) / 2)}"
            ),
            answer = bn(sum),
            numericAnswer = sum.toDouble()
        )
    }

    private fun oddSeriesSum(rng: Random): MathPracticeProblem {
        val n = rng.nextInt(5, 31)
        val sum = n * n
        return MathPracticeProblem(
            question = "১ + ৩ + ৫ + ... + ${bn(2 * n - 1)} এর যোগফল কত?",
            steps = listOf(
                "পদ সংখ্যা = ${bn(n)}টি",
                "বিজোড় সংখ্যার যোগফল = পদসংখ্যা² = ${bn(n)}² = ${bn(sum)}"
            ),
            answer = bn(sum),
            numericAnswer = sum.toDouble()
        )
    }

    private fun evenSeriesSum(rng: Random): MathPracticeProblem {
        val n = rng.nextInt(5, 31)
        val sum = n * (n + 1)
        return MathPracticeProblem(
            question = "২ + ৪ + ৬ + ... + ${bn(2 * n)} এর যোগফল কত?",
            steps = listOf(
                "পদ সংখ্যা = ${bn(n)}টি",
                "জোড় সংখ্যার যোগফল = n(n+১) = ${bn(n)} × ${bn(n + 1)} = ${bn(sum)}"
            ),
            answer = bn(sum),
            numericAnswer = sum.toDouble()
        )
    }

    private fun squareSeriesSum(rng: Random): MathPracticeProblem {
        val n = rng.nextInt(5, 21)
        val sum = n.toLong() * (n + 1) * (2L * n + 1) / 6
        return MathPracticeProblem(
            question = "১² + ২² + ... + ${bn(n)}² এর যোগফল কত?",
            steps = listOf(
                "সূত্র: যোগফল = n(n+১)(২n+১)/৬",
                "= ${bn(n)} × ${bn(n + 1)} × ${bn(2 * n + 1)} / ৬",
                "= ${bn(sum)}"
            ),
            answer = bn(sum),
            numericAnswer = sum.toDouble()
        )
    }

    private fun cubeSeriesSum(rng: Random): MathPracticeProblem {
        val n = rng.nextInt(4, 13)
        val sum = (n.toLong() * (n + 1) / 2).let { it * it }
        return MathPracticeProblem(
            question = "১³ + ২³ + ... + ${bn(n)}³ এর যোগফল কত?",
            steps = listOf(
                "সূত্র: যোগফল = {n(n+১)/২}²",
                "= {${bn(n)} × ${bn(n + 1)} / ২}² = ${bn(n * (n + 1) / 2)}²",
                "= ${bn(sum)}"
            ),
            answer = bn(sum),
            numericAnswer = sum.toDouble()
        )
    }

    private fun logPower(rng: Random): MathPracticeProblem {
        val base = rng.nextInt(2, 6)
        val k = rng.nextInt(2, 7)
        val value = base.toDouble().pow(k).toLong()
        return MathPracticeProblem(
            question = "log_(${bn(base)})(${bn(value)}) এর মান কত?",
            steps = listOf(
                "সূত্র: log_a(m^n) = n × log_a(m)",
                "${bn(value)} = ${bn(base)}^${bn(k)}",
                "log_(${bn(base)})(${bn(base)}^${bn(k)}) = ${bn(k)} × ১ = ${bn(k)}"
            ),
            answer = bn(k),
            numericAnswer = k.toDouble()
        )
    }

    private fun logBaseChange(rng: Random): MathPracticeProblem {
        val base = rng.nextInt(2, 6)
        val k = rng.nextInt(2, 7)
        val value = base.toDouble().pow(k).toLong()
        val reciprocal = 1.0 / k
        return MathPracticeProblem(
            question = "log_(${bn(base)})(${bn(value)}) = ${bn(k)} হলে, log_(${bn(value)})(${bn(base)}) এর মান কত? (দশমিক ২ ঘর)",
            steps = listOf(
                "সূত্র: log_a(b) = log_c(b) / log_c(a) — এবং log_a(b) × log_b(a) = ১",
                "log_(${bn(value)})(${bn(base)}) = ১ / ${bn(k)}",
                "= ${fmt(reciprocal)}"
            ),
            answer = fmt(reciprocal),
            numericAnswer = reciprocal,
            tolerance = 0.02
        )
    }

    private fun factorMiddleTerm(rng: Random): MathPracticeProblem {
        var a = rng.nextInt(2, 8)
        var b = rng.nextInt(2, 8)
        while (a == b) b = rng.nextInt(2, 8)
        if (a < b) { val t = a; a = b; b = t }
        return MathPracticeProblem(
            question = "x² + ${bn(a + b)}x + ${bn(a * b)} এর উৎপাদকে (x + ${bn(a)})(x + ${bn(b)}) — বড় ধ্রুবকটি কত?",
            steps = listOf(
                "দুই সংখ্যা খুঁজি যাদের যোগফল ${bn(a + b)} ও গুণফল ${bn(a * b)}",
                "সংখ্যা দুটি = ${bn(b)} ও ${bn(a)}",
                "উৎপাদক = (x + ${bn(b)})(x + ${bn(a)}); বড় ধ্রুবক = ${bn(a)}"
            ),
            answer = bn(a),
            numericAnswer = a.toDouble()
        )
    }

    private fun exponentDivide(rng: Random): MathPracticeProblem {
        val base = rng.nextInt(2, 6)
        val m = rng.nextInt(4, 9)
        val n = rng.nextInt(1, m - 1)
        val value = base.toDouble().pow(m - n).toLong()
        return MathPracticeProblem(
            question = "${bn(base)}^${bn(m)} ÷ ${bn(base)}^${bn(n)} এর মান কত?",
            steps = listOf(
                "সূত্র: a^m ÷ a^n = a^(m-n)",
                "= ${bn(base)}^(${bn(m)} - ${bn(n)}) = ${bn(base)}^${bn(m - n)}",
                "= ${bn(value)}"
            ),
            answer = bn(value),
            numericAnswer = value.toDouble()
        )
    }

    private fun exponentMultiply(rng: Random): MathPracticeProblem {
        val base = rng.nextInt(2, 6)
        val m = rng.nextInt(2, 5)
        val n = rng.nextInt(2, 5)
        val value = base.toDouble().pow(m + n).toLong()
        return MathPracticeProblem(
            question = "${bn(base)}^${bn(m)} × ${bn(base)}^${bn(n)} এর মান কত?",
            steps = listOf(
                "সূত্র: a^m × a^n = a^(m+n)",
                "= ${bn(base)}^(${bn(m)} + ${bn(n)}) = ${bn(base)}^${bn(m + n)}",
                "= ${bn(value)}"
            ),
            answer = bn(value),
            numericAnswer = value.toDouble()
        )
    }

    private fun pascalRowSum(rng: Random): MathPracticeProblem {
        val n = rng.nextInt(3, 9)
        val sum = 2.0.pow(n).toLong()
        return MathPracticeProblem(
            question = "(a + b)^${bn(n)} বিস্তৃতির সহগগুলোর যোগফল কত?",
            steps = listOf(
                "প্যাসকেলের ত্রিভুজের n-তম সারির সহগগুলোর যোগফল = ২ⁿ",
                "যোগফল = ২^${bn(n)} = ${bn(sum)}"
            ),
            answer = bn(sum),
            numericAnswer = sum.toDouble()
        )
    }

    private fun sumOfCubesEval(rng: Random): MathPracticeProblem {
        val a = rng.nextInt(2, 7)
        val b = rng.nextInt(2, 7)
        val value = a * a * a + b * b * b
        return MathPracticeProblem(
            question = "x = ${bn(a)}, y = ${bn(b)} হলে x³ + y³ এর মান কত?",
            steps = listOf(
                "সূত্র: a³ + b³ = (a + b)(a² - ab + b²)",
                "= ${bn(a + b)} × (${bn(a * a)} - ${bn(a * b)} + ${bn(b * b)})",
                "= ${bn(a + b)} × ${bn(a * a - a * b + b * b)} = ${bn(value)}"
            ),
            answer = bn(value),
            numericAnswer = value.toDouble()
        )
    }

    private fun zeroDivided(rng: Random): MathPracticeProblem {
        val n = rng.nextInt(2, 10)
        return MathPracticeProblem(
            question = "০ ÷ ${bn(n)} এর মান কত?",
            steps = listOf(
                "০ কে যেকোনো অশূন্য সংখ্যা দিয়ে ভাগ করলে ভাগফল ০",
                "০ ÷ ${bn(n)} = ০ (লক্ষ করুন: ${bn(n)} ÷ ০ অসংজ্ঞায়িত)"
            ),
            answer = "০",
            numericAnswer = 0.0
        )
    }

    private fun powerZero(rng: Random): MathPracticeProblem {
        val a = rng.nextInt(2, 10)
        val b = rng.nextInt(2, 10)
        return MathPracticeProblem(
            question = "${bn(a)}⁰ + ${bn(b)}⁰ এর মান কত?",
            steps = listOf(
                "সূত্র: x⁰ = ১ (যেকোনো অশূন্য x)",
                "= ১ + ১ = ২"
            ),
            answer = "২",
            numericAnswer = 2.0
        )
    }

    // ------------------------------------------------------------------
    // সংখ্যা তত্ত্ব
    // ------------------------------------------------------------------

    private fun lcmGcdProduct(rng: Random): MathPracticeProblem {
        val g = rng.nextInt(2, 11)
        val a = rng.nextInt(1, 6)
        var b = rng.nextInt(a + 1, 9)
        while (gcd(a, b) != 1) b = rng.nextInt(a + 1, 10)
        val n1 = g * a
        val n2 = g * b
        val l = g * a * b
        return MathPracticeProblem(
            question = "দুটি সংখ্যার গসাগু ${bn(g)} ও লসাগু ${bn(l)}। একটি সংখ্যা ${bn(n1)} হলে অপরটি কত?",
            steps = listOf(
                "সূত্র: সংখ্যা দুটির গুণফল = লসাগু × গসাগু",
                "অপর সংখ্যা = (${bn(l)} × ${bn(g)}) / ${bn(n1)}",
                "= ${bn(n2)}"
            ),
            answer = bn(n2),
            numericAnswer = n2.toDouble()
        )
    }

    private fun primeFactor(rng: Random): MathPracticeProblem {
        val pairs = listOf(
            91 to 7, 87 to 3, 119 to 7, 143 to 11, 221 to 13, 209 to 11,
            95 to 5, 51 to 3, 57 to 3, 111 to 3, 77 to 7, 85 to 5,
            115 to 5, 187 to 11, 203 to 7, 247 to 13, 259 to 7, 289 to 17
        )
        val (n, f) = pairs.random(rng)
        return MathPracticeProblem(
            question = "${bn(n)} সংখ্যাটির ক্ষুদ্রতম মৌলিক গুণনীয়ক কত?",
            steps = listOf(
                "ক্রমান্বয়ে মৌলিক সংখ্যা (২, ৩, ৫, ৭, ১১, ...) দিয়ে ভাগ করুন",
                "${bn(n)} ÷ ${bn(f)} = ${bn(n / f)} — বিভাজ্য",
                "ক্ষুদ্রতম মৌলিক গুণনীয়ক = ${bn(f)}"
            ),
            answer = bn(f),
            numericAnswer = f.toDouble()
        )
    }

    private fun primeCount(rng: Random): MathPracticeProblem {
        val map = mapOf(10 to 4, 20 to 8, 50 to 15, 100 to 25)
        val n = map.keys.random(rng)
        val count = map[n]!!
        return MathPracticeProblem(
            question = "১ থেকে ${bn(n)} পর্যন্ত মৌলিক সংখ্যা কতটি?",
            steps = listOf(
                "মৌলিক সংখ্যা = যার মাত্র দুটি গুণনীয়ক (১ ও সংখ্যাটি)",
                "১ থেকে ${bn(n)} পর্যন্ত মৌলিক সংখ্যা = ${bn(count)}টি"
            ),
            answer = bn(count),
            numericAnswer = count.toDouble()
        )
    }

    private fun divisibility11(rng: Random): MathPracticeProblem {
        val k = rng.nextInt(12, 46)
        val n = 11 * k
        return MathPracticeProblem(
            question = "${bn(n)} কি ১১ দ্বারা বিভাজ্য? হ্যাঁ হলে ভাগফল কত?",
            steps = listOf(
                "বিজোড় ও জোড় স্থানের অংকের যোগফলের পার্থক্য ০ বা ১১ হলে ১১ দ্বারা বিভাজ্য",
                "${bn(n)} ÷ ১১ = ${bn(k)}",
                "ভাগফল = ${bn(k)}"
            ),
            answer = bn(k),
            numericAnswer = k.toDouble()
        )
    }

    private fun divisibility3(rng: Random): MathPracticeProblem {
        val k = rng.nextInt(25, 151)
        val n = 3 * k
        return MathPracticeProblem(
            question = "${bn(n)} কি ৩ দ্বারা বিভাজ্য? হ্যাঁ হলে ভাগফল কত?",
            steps = listOf(
                "অংকগুলোর যোগফল ৩ দ্বারা বিভাজ্য হলে সংখ্যাটিও বিভাজ্য",
                "${bn(n)} ÷ ৩ = ${bn(k)}",
                "ভাগফল = ${bn(k)}"
            ),
            answer = bn(k),
            numericAnswer = k.toDouble()
        )
    }

    private fun squareDiffConsecutive(rng: Random): MathPracticeProblem {
        val n = rng.nextInt(12, 61)
        val diff = 2 * n + 1
        val larger = n + 1
        return MathPracticeProblem(
            question = "দুটি ক্রমিক সংখ্যার বর্গের অন্তর ${bn(diff)} হলে বড় সংখ্যাটি কত?",
            steps = listOf(
                "সূত্র: বড় সংখ্যা = (অন্তর + ১) / ২",
                "= (${bn(diff)} + ১) / ২",
                "= ${bn(larger)}"
            ),
            answer = bn(larger),
            numericAnswer = larger.toDouble()
        )
    }

    private fun divisionRemainder(rng: Random): MathPracticeProblem {
        val divisor = rng.nextInt(6, 21)
        val quotient = rng.nextInt(5, 31)
        val remainder = rng.nextInt(1, divisor)
        val dividend = divisor * quotient + remainder
        return MathPracticeProblem(
            question = "ভাজক ${bn(divisor)}, ভাগফল ${bn(quotient)} ও ভাগশেষ ${bn(remainder)} হলে ভাজ্য কত?",
            steps = listOf(
                "সূত্র: ভাজ্য = ভাজক × ভাগফল + ভাগশেষ",
                "= ${bn(divisor)} × ${bn(quotient)} + ${bn(remainder)}",
                "= ${bn(dividend)}"
            ),
            answer = bn(dividend),
            numericAnswer = dividend.toDouble()
        )
    }

    // ------------------------------------------------------------------
    // দ্রুত গুণ-ভাগ ও বর্গ-বর্গমূল শর্টকাট
    // ------------------------------------------------------------------

    private fun multiplyBy5(rng: Random): MathPracticeProblem {
        val n = rng.nextInt(10, 101) * 2
        val product = n * 5
        return MathPracticeProblem(
            question = "${bn(n)} × ৫ = ?",
            steps = listOf(
                "শর্টকাট: সংখ্যাটিকে অর্ধেক করে ১০ দিয়ে গুণ",
                "${bn(n)} ÷ ২ = ${bn(n / 2)}; ${bn(n / 2)} × ১০ = ${bn(product)}"
            ),
            answer = bn(product),
            numericAnswer = product.toDouble()
        )
    }

    private fun multiplyBy25(rng: Random): MathPracticeProblem {
        val k = rng.nextInt(10, 61)
        val n = 4 * k
        val product = n * 25
        return MathPracticeProblem(
            question = "${bn(n)} × ২৫ = ?",
            steps = listOf(
                "শর্টকাট: সংখ্যাটিকে ৪ দিয়ে ভাগ করে ১০০ দিয়ে গুণ",
                "${bn(n)} ÷ ৪ = ${bn(k)}; ${bn(k)} × ১০০ = ${bn(product)}"
            ),
            answer = bn(product),
            numericAnswer = product.toDouble()
        )
    }

    private fun multiplyBy11(rng: Random): MathPracticeProblem {
        val a = rng.nextInt(1, 9)
        var b = rng.nextInt(1, 9)
        while (a + b >= 10) b = rng.nextInt(1, 9)
        val n = 10 * a + b
        val product = n * 11
        return MathPracticeProblem(
            question = "${bn(n)} × ১১ = ?",
            steps = listOf(
                "শর্টকাট: দুই প্রান্তের অঙ্ক ফাঁক করে মাঝে অঙ্কদ্বয়ের যোগফল বসাও",
                "অঙ্ক: ${bn(a)} ও ${bn(b)}; যোগফল = ${bn(a + b)}",
                "উত্তর = ${bn(product)}"
            ),
            answer = bn(product),
            numericAnswer = product.toDouble()
        )
    }

    private fun crossMultiplication(rng: Random): MathPracticeProblem {
        val a = rng.nextInt(2, 10)
        val b = rng.nextInt(2, 10)
        val c = rng.nextInt(2, 10)
        val d = rng.nextInt(2, 10)
        val n1 = 10 * a + b
        val n2 = 10 * c + d
        val product = n1 * n2
        return MathPracticeProblem(
            question = "${bn(n1)} × ${bn(n2)} = ? (ক্রস পদ্ধতি)",
            steps = listOf(
                "একক স্থান = B×D = ${bn(b * d)}",
                "মাঝের স্থান = A×D + B×C = ${bn(a * d + b * c)} (হাতে থাকা অংকসহ)",
                "শত স্থান = A×C = ${bn(a * c)}; মোট ফল = ${bn(product)}"
            ),
            answer = bn(product),
            numericAnswer = product.toDouble()
        )
    }

    private fun sqrtEnding5(rng: Random): MathPracticeProblem {
        val t = rng.nextInt(2, 10)
        val root = 10 * t + 5
        return MathPracticeProblem(
            question = "${bn(root * root)} এর বর্গমূল কত?",
            steps = listOf(
                "শেষ অঙ্ক ৫ → বর্গমূলের শেষে ৫",
                "বাম অংশ ${bn(t)}: ${bn(t)} × ${bn(t + 1)} = ${bn(t * (t + 1))}",
                "বর্গমূল = ${bn(t * (t + 1))} এর পরে ৫ → ${bn(root)}"
            ),
            answer = bn(root),
            numericAnswer = root.toDouble()
        )
    }

    private fun squareEnding5(rng: Random): MathPracticeProblem {
        val t = rng.nextInt(2, 10)
        val root = 10 * t + 5
        val square = t * (t + 1) * 100 + 25
        return MathPracticeProblem(
            question = "${bn(root)} এর বর্গ কত?",
            steps = listOf(
                "শর্টকাট: প্রথম অঙ্ক × পরের সংখ্যা, শেষে ২৫ বসাও",
                "${bn(t)} × ${bn(t + 1)} = ${bn(t * (t + 1))}; শেষে ২৫",
                "${bn(root)}² = ${bn(square)}"
            ),
            answer = bn(square),
            numericAnswer = square.toDouble()
        )
    }

    private fun cubeRootTrick(rng: Random): MathPracticeProblem {
        val n = rng.nextInt(10, 22)
        val cube = n.toLong() * n * n
        return MathPracticeProblem(
            question = "${bn(cube)} এর ঘনমূল কত?",
            steps = listOf(
                "শেষ অঙ্ক দেখে ঘনমূলের শেষ অঙ্ক অনুমান (৮ → ২, ৭ → ৩, ...)",
                "${bn(n)}³ = ${bn(cube)}",
                "ঘনমূল = ${bn(n)}"
            ),
            answer = bn(n),
            numericAnswer = n.toDouble()
        )
    }

    private fun sqrtApprox(rng: Random): MathPracticeProblem {
        val k = rng.nextInt(4, 13)
        val n = k * k
        val d = rng.nextInt(1, 2 * k)
        val x = n + d
        val approx = k + d / (2.0 * k)
        return MathPracticeProblem(
            question = "√${bn(x)} এর আসন্ন মান নির্ণয় করুন (দশমিক ২ ঘর)।",
            steps = listOf(
                "সূত্র: √x ≈ √N + (x - N)/২√N (N = নিকটতম পূর্ণবর্গ ${bn(n)})",
                "≈ ${bn(k)} + ${bn(d)}/(২ × ${bn(k)})",
                "= ${bn(k)} + ${fmt(d / (2.0 * k), 3)} ≈ ${fmt(approx)}"
            ),
            answer = fmt(approx),
            numericAnswer = approx,
            tolerance = 0.2
        )
    }

    private fun fractionCompare(rng: Random): MathPracticeProblem {
        val b = rng.nextInt(3, 10)
        val d = rng.nextInt(3, 10)
        var a = rng.nextInt(1, b)
        var c = rng.nextInt(1, d)
        while (b * c == a * d) {
            a = rng.nextInt(1, b)
            c = rng.nextInt(1, d)
        }
        val diff = abs(b * c - a * d)
        val firstLarger = a * d > b * c
        return MathPracticeProblem(
            question = "${bn(a)}/${bn(b)} ও ${bn(c)}/${bn(d)} — আড়গুণন পদ্ধতিতে (b×c) ও (a×d) এর পার্থক্য কত?",
            steps = listOf(
                "আড়গুণফল: ${bn(b)} × ${bn(c)} = ${bn(b * c)} এবং ${bn(a)} × ${bn(d)} = ${bn(a * d)}",
                "পার্থক্য = ${bn(diff)}",
                "তাই ${if (firstLarger) "${bn(a)}/${bn(b)}" else "${bn(c)}/${bn(d)}"} বড়"
            ),
            answer = bn(diff),
            numericAnswer = diff.toDouble()
        )
    }

    private fun fractionToPercent(rng: Random): MathPracticeProblem {
        val pairs = listOf(1 to 2, 1 to 4, 3 to 4, 2 to 5, 3 to 5, 4 to 5, 1 to 8, 5 to 8, 7 to 8, 2 to 3)
        val (a, b) = pairs.random(rng)
        val pct = a * 100.0 / b
        return MathPracticeProblem(
            question = "${bn(a)}/${bn(b)} কে শতকরায় প্রকাশ করুন।",
            steps = listOf(
                "সূত্র: ভগ্নাংশ × ১০০%",
                "= ${bn(a)}/${bn(b)} × ১০০ = ${fmt(pct)}%"
            ),
            answer = "${fmt(pct)}%",
            numericAnswer = pct
        )
    }

    private fun percentDenominator(rng: Random): MathPracticeProblem {
        val p = listOf(5, 10, 20, 25, 40, 50, 60, 75, 80).random(rng)
        val denom = 100 / gcd(p, 100)
        return MathPracticeProblem(
            question = "${bn(p)}% কে সরলতম ভগ্নাংশে প্রকাশ করলে হর (নিচের সংখ্যা) কত হবে?",
            steps = listOf(
                "${bn(p)}% = ${bn(p)}/১০০",
                "সরল করে: ${bn(p / gcd(p, 100))}/${bn(denom)}",
                "হর = ${bn(denom)}"
            ),
            answer = bn(denom),
            numericAnswer = denom.toDouble()
        )
    }

    private fun fractionLcm(rng: Random): MathPracticeProblem {
        val cases = listOf(
            listOf(1, 4, 3, 4), listOf(2, 5, 3, 10), listOf(1, 6, 1, 9), listOf(1, 2, 1, 3)
        )
        val (a, b, c, d) = cases.random(rng)
        val numLcm = lcm(a, c).toDouble()
        val denGcd = gcd(b, d).toDouble()
        val value = numLcm / denGcd
        return MathPracticeProblem(
            question = "${bn(a)}/${bn(b)} ও ${bn(c)}/${bn(d)} ভগ্নাংশ দুটির লসাগু কত (দশমিকে)?",
            steps = listOf(
                "লসাগু = লবের লসাগু / হরের গসাগু",
                "লবের লসাগু = LCM(${bn(a)}, ${bn(c)}) = ${bn(numLcm.toLong())}; হরের গসাগু = GCD(${bn(b)}, ${bn(d)}) = ${bn(denGcd.toLong())}",
                "লসাগু = ${bn(numLcm.toLong())}/${bn(denGcd.toLong())} = ${fmt(value)}"
            ),
            answer = fmt(value),
            numericAnswer = value,
            tolerance = 0.02
        )
    }

    private fun diceProbability(rng: Random): MathPracticeProblem {
        val cases = listOf(
            Triple("জোড় সংখ্যা", 3, 50.0),
            Triple("বিজোড় সংখ্যা", 3, 50.0),
            Triple("মৌলিক সংখ্যা (২, ৩, ৫)", 3, 50.0),
            Triple("৪ এর চেয়ে বড় সংখ্যা", 2, 33.33)
        )
        val (desc, favorable, pct) = cases.random(rng)
        return MathPracticeProblem(
            question = "একটি ছক্কা নিক্ষেপ করলে ${desc} আসার সম্ভাবনা শতকরা কত?",
            steps = listOf(
                "অনুকূল ফল = ${bn(favorable)}টি; মোট ফল = ৬টি",
                "সম্ভাবনা = ${bn(favorable)}/৬",
                "শতকরায় = ${fmt(pct)}%"
            ),
            answer = "${fmt(pct)}%",
            numericAnswer = pct
        )
    }

    // ------------------------------------------------------------------
    // জ্যামিতি — কোণ, ত্রিভুজ, ত্রিকোণমিতি
    // ------------------------------------------------------------------

    private fun thirdAngle(rng: Random): MathPracticeProblem {
        var a = rng.nextInt(30, 100)
        var b = rng.nextInt(20, a)
        while (a + b >= 180) a = rng.nextInt(30, 100)
        val c = 180 - a - b
        return MathPracticeProblem(
            question = "ত্রিভুজের দুটি কোণ ${bn(a)}° ও ${bn(b)}° হলে তৃতীয় কোণটি কত?",
            steps = listOf(
                "তিন কোণের সমষ্টি = ১৮০°",
                "তৃতীয় কোণ = ১৮০ - (${bn(a)} + ${bn(b)}) = ${bn(c)}°"
            ),
            answer = "${bn(c)}°",
            numericAnswer = c.toDouble()
        )
    }

    private fun supplementaryAngle(rng: Random): MathPracticeProblem {
        val a = rng.nextInt(20, 161)
        val supp = 180 - a
        return MathPracticeProblem(
            question = "${bn(a)}° কোণের সম্পূরক কোণ কত?",
            steps = listOf(
                "সম্পূরক কোণের যোগফল ১৮০°",
                "সম্পূরক = ১৮০ - ${bn(a)} = ${bn(supp)}°"
            ),
            answer = "${bn(supp)}°",
            numericAnswer = supp.toDouble()
        )
    }

    private fun complementaryAngle(rng: Random): MathPracticeProblem {
        val a = rng.nextInt(10, 81)
        val comp = 90 - a
        return MathPracticeProblem(
            question = "${bn(a)}° কোণের পূরক কোণ কত?",
            steps = listOf(
                "পূরক কোণের যোগফল ৯০°",
                "পূরক = ৯০ - ${bn(a)} = ${bn(comp)}°"
            ),
            answer = "${bn(comp)}°",
            numericAnswer = comp.toDouble()
        )
    }

    private fun arcLength(rng: Random): MathPracticeProblem {
        val r = rng.nextInt(5, 21)
        val theta = rng.nextInt(2, 7)
        val s = r * theta
        return MathPracticeProblem(
            question = "ব্যাসার্ধ ${bn(r)} সেমি এবং কেন্দ্রস্থ কোণ ${bn(theta)} রেডিয়ান হলে চাপের দৈর্ঘ্য কত?",
            steps = listOf(
                "সূত্র: চাপ s = rθ (θ রেডিয়ানে)",
                "= ${bn(r)} × ${bn(theta)} = ${bn(s)} সেমি"
            ),
            answer = "${bn(s)} সেমি",
            numericAnswer = s.toDouble()
        )
    }

    private fun polygonAngleSum(rng: Random): MathPracticeProblem {
        val n = rng.nextInt(5, 13)
        val sum = (2 * n - 4) * 90
        return MathPracticeProblem(
            question = "${bn(n)} বাহুবিশিষ্ট বহুভুজের অন্তঃস্থ কোণগুলোর সমষ্টি কত?",
            steps = listOf(
                "সূত্র: কোণের সমষ্টি = (২n - ৪) × ৯০°",
                "= (${bn(2 * n)} - ৪) × ৯০ = ${bn(2 * n - 4)} × ৯০",
                "= ${bn(sum)}°"
            ),
            answer = "${bn(sum)}°",
            numericAnswer = sum.toDouble()
        )
    }

    private fun polygonDiagonals(rng: Random): MathPracticeProblem {
        val n = rng.nextInt(5, 13)
        val diagonals = n * (n - 3) / 2
        return MathPracticeProblem(
            question = "${bn(n)} বাহুবিশিষ্ট বহুভুজে কর্ণের সংখ্যা কত?",
            steps = listOf(
                "সূত্র: কর্ণ = n(n-৩)/২",
                "= ${bn(n)} × ${bn(n - 3)} / ২ = ${bn(n * (n - 3))} / ২",
                "= ${bn(diagonals)}টি"
            ),
            answer = "${bn(diagonals)}টি",
            numericAnswer = diagonals.toDouble()
        )
    }

    private val pythTriples = listOf(
        Triple(3, 4, 5), Triple(5, 12, 13), Triple(8, 15, 17),
        Triple(7, 24, 25), Triple(20, 21, 29)
    )

    private fun heronsArea(rng: Random): MathPracticeProblem {
        val (a, b, c) = pythTriples.random(rng)
        val s = (a + b + c) / 2.0
        val area = a * b / 2.0
        return MathPracticeProblem(
            question = "${bn(a)}, ${bn(b)}, ${bn(c)} বাহুবিশিষ্ট ত্রিভুজের ক্ষেত্রফল কত (হেরনের সূত্রে)?",
            steps = listOf(
                "অর্ধপরিসীমা s = (${bn(a)} + ${bn(b)} + ${bn(c)}) / ২ = ${fmt(s)}",
                "ক্ষেত্রফল = √(s(s-a)(s-b)(s-c)) = √(${fmt(s)} × ${fmt(s - a)} × ${fmt(s - b)} × ${fmt(s - c)})",
                "= √${fmt(s * (s - a) * (s - b) * (s - c))} = ${fmt(area)} বর্গ একক"
            ),
            answer = "${fmt(area)} বর্গ একক",
            numericAnswer = area
        )
    }

    private fun pythagorasHypotenuse(rng: Random): MathPracticeProblem {
        val (a, b, c) = pythTriples.random(rng)
        return MathPracticeProblem(
            question = "সমকোণী ত্রিভুজের লম্ব ${bn(a)} ও ভূমি ${bn(b)} হলে অতিভুজ কত?",
            steps = listOf(
                "অতিভুজ² = লম্ব² + ভূমি²",
                "= ${bn(a * a)} + ${bn(b * b)} = ${bn(c * c)}",
                "অতিভুজ = ${bn(c)}"
            ),
            answer = bn(c),
            numericAnswer = c.toDouble()
        )
    }

    private fun pythagoreanTripleFind(rng: Random): MathPracticeProblem {
        val (a, b, c) = pythTriples.random(rng)
        return MathPracticeProblem(
            question = "পিথাগোরাস ত্রয়ীতে দুটি বাহু ${bn(a)} ও ${bn(b)} হলে তৃতীয় বাহু (অতিভুজ) কত?",
            steps = listOf(
                "ত্রয়ীর সংখ্যাগুলো: a² + b² = c²",
                "${bn(a)}² + ${bn(b)}² = ${bn(a * a)} + ${bn(b * b)} = ${bn(c * c)}",
                "তৃতীয় বাহু = ${bn(c)}"
            ),
            answer = bn(c),
            numericAnswer = c.toDouble()
        )
    }

    private fun rectangleDiagonal(rng: Random): MathPracticeProblem {
        val (l, w, d) = pythTriples.random(rng)
        return MathPracticeProblem(
            question = "আয়তক্ষেত্রের দৈর্ঘ্য ${bn(l)} সেমি ও প্রস্থ ${bn(w)} সেমি হলে কর্ণের দৈর্ঘ্য কত?",
            steps = listOf(
                "কর্ণ = √(l² + w²)",
                "= √(${bn(l * l)} + ${bn(w * w)}) = √${bn(d * d)}",
                "= ${bn(d)} সেমি"
            ),
            answer = "${bn(d)} সেমি",
            numericAnswer = d.toDouble()
        )
    }

    private fun perpBaseSwap(rng: Random): MathPracticeProblem {
        val (a, b, c) = pythTriples.random(rng)
        return MathPracticeProblem(
            question = "সমকোণী ত্রিভুজে অতিভুজ ${bn(c)} এবং একটি কোণের লম্ব ${bn(a)} হলে ঐ কোণের ভূমি কত?",
            steps = listOf(
                "ভূমি² = অতিভুজ² - লম্ব²",
                "= ${bn(c * c)} - ${bn(a * a)} = ${bn(b * b)}",
                "ভূমি = ${bn(b)}"
            ),
            answer = bn(b),
            numericAnswer = b.toDouble()
        )
    }

    private fun isoscelesArea(rng: Random): MathPracticeProblem {
        val quads = listOf(
            listOf(5, 6, 4), listOf(5, 8, 3), listOf(13, 24, 5), listOf(10, 12, 8),
            listOf(13, 10, 12), listOf(17, 16, 15), listOf(25, 14, 24), listOf(41, 18, 40)
        )
        val (a, b, h) = quads.random(rng)
        val area = b * h / 2.0
        return MathPracticeProblem(
            question = "সমদ্বিবাহু ত্রিভুজের সমান বাহু ${bn(a)} সেমি ও ভূমি ${bn(b)} সেমি হলে ক্ষেত্রফল কত?",
            steps = listOf(
                "উচ্চতা = √(a² - (b/২)²) = √(${bn(a * a)} - ${bn((b / 2) * (b / 2))}) = ${bn(h)} সেমি",
                "ক্ষেত্রফল = (b/৪)√(৪a² - b²) = ½ × ${bn(b)} × ${bn(h)}",
                "= ${fmt(area)} বর্গ সেমি"
            ),
            answer = "${fmt(area)} বর্গ সেমি",
            numericAnswer = area
        )
    }

    private fun equilateralArea(rng: Random): MathPracticeProblem {
        val a = rng.nextInt(2, 13)
        val area = 0.433 * a * a
        return MathPracticeProblem(
            question = "বাহু ${bn(a)} সেমি বিশিষ্ট সমবাহু ত্রিভুজের ক্ষেত্রফল কত? (√৩ ≈ ১.৭৩২)",
            steps = listOf(
                "ক্ষেত্রফল = (√৩/৪) × a²",
                "= (১.৭৩২/৪) × ${bn(a * a)}",
                "= ${fmt(area)} বর্গ সেমি"
            ),
            answer = "${fmt(area)} বর্গ সেমি",
            numericAnswer = area,
            tolerance = 0.5
        )
    }

    private fun equilateralHeight(rng: Random): MathPracticeProblem {
        val a = rng.nextInt(4, 21)
        val height = 0.866 * a
        return MathPracticeProblem(
            question = "বাহু ${bn(a)} সেমি বিশিষ্ট সমবাহু ত্রিভুজের উচ্চতা কত? (√৩ ≈ ১.৭৩২)",
            steps = listOf(
                "উচ্চতা = (√৩/২) × a",
                "= ০.৮৬৬ × ${bn(a)}",
                "= ${fmt(height)} সেমি"
            ),
            answer = "${fmt(height)} সেমি",
            numericAnswer = height,
            tolerance = 0.3
        )
    }

    private fun squareAreaFromDiagonal(rng: Random): MathPracticeProblem {
        val d = rng.nextInt(2, 16) * 2
        val area = d * d / 2.0
        return MathPracticeProblem(
            question = "বর্গক্ষেত্রের কর্ণ ${bn(d)} সেমি হলে ক্ষেত্রফল কত?",
            steps = listOf(
                "সূত্র: ক্ষেত্রফল = ½ × (কর্ণ)²",
                "= ½ × ${bn(d * d)}",
                "= ${fmt(area)} বর্গ সেমি"
            ),
            answer = "${fmt(area)} বর্গ সেমি",
            numericAnswer = area
        )
    }

    private fun medianAreaSplit(rng: Random): MathPracticeProblem {
        val area = rng.nextInt(6, 31) * 2
        val half = area / 2.0
        return MathPracticeProblem(
            question = "ক্ষেত্রফল ${bn(area)} বর্গসেমি বিশিষ্ট ত্রিভুজের একটি মধ্যমা টানলে প্রতিটি অংশের ক্ষেত্রফল কত হবে?",
            steps = listOf(
                "মধ্যমা ত্রিভুজকে সমান দুই ভাগে ভাগ করে",
                "প্রতিটি অংশ = ${bn(area)} / ২",
                "= ${fmt(half)} বর্গসেমি"
            ),
            answer = "${fmt(half)} বর্গসেমি",
            numericAnswer = half
        )
    }

    private fun diagonalBisectSum(rng: Random): MathPracticeProblem {
        val d1 = rng.nextInt(3, 13) * 2
        val d2 = rng.nextInt(3, 13) * 2
        val sum = (d1 + d2) / 2.0
        return MathPracticeProblem(
            question = "সামান্তরিকের কর্ণদ্বয়ের দৈর্ঘ্য ${bn(d1)} সেমি ও ${bn(d2)} সেমি। কর্ণদ্বয় পরস্পরকে সমদ্বিখণ্ডিত করলে ছোট অংশদুটির যোগফল কত?",
            steps = listOf(
                "কর্ণদ্বয় পরস্পরকে সমদ্বিখণ্ডিত করে",
                "অংশদুটি = ${bn(d1)}/২ ও ${bn(d2)}/২",
                "যোগফল = ${bn(d1 / 2)} + ${bn(d2 / 2)} = ${fmt(sum)} সেমি"
            ),
            answer = "${fmt(sum)} সেমি",
            numericAnswer = sum
        )
    }

    private fun isoscelesRightHyp(rng: Random): MathPracticeProblem {
        val k = rng.nextInt(4, 16)
        val hyp = 1.414 * k
        return MathPracticeProblem(
            question = "সমদ্বিবাহু সমকোণী ত্রিভুজের সমান বাহুদ্বয় ${bn(k)} সেমি হলে অতিভুজ কত? (√২ ≈ ১.৪১৪)",
            steps = listOf(
                "অতিভুজ = বাহু × √২",
                "= ${bn(k)} × ১.৪১৪",
                "= ${fmt(hyp)} সেমি"
            ),
            answer = "${fmt(hyp)} সেমি",
            numericAnswer = hyp,
            tolerance = 0.3
        )
    }

    // ------------------------------------------------------------------
    // ত্রিকোণমিতি
    // ------------------------------------------------------------------

    private fun trigonometryBasics(rng: Random): MathPracticeProblem {
        val angle = listOf(30, 45, 60).random(rng)
        val (sin, cos) = when (angle) {
            30 -> 0.5 to sqrt(3.0) / 2
            45 -> sqrt(2.0) / 2 to sqrt(2.0) / 2
            else -> sqrt(3.0) / 2 to 0.5
        }
        return MathPracticeProblem(
            question = "sin ${bn(angle)}° + cos ${bn(angle)}° = ? (দশমিক ২ ঘর)",
            steps = listOf(
                "sin ${bn(angle)}° = ${fmt(sin, 3)}, cos ${bn(angle)}° = ${fmt(cos, 3)}",
                "যোগফল = ${fmt(sin + cos)}"
            ),
            answer = fmt(sin + cos),
            numericAnswer = sin + cos,
            tolerance = 0.02
        )
    }

    private fun sinCosIdentity(rng: Random): MathPracticeProblem {
        val triples = listOf(Triple(3, 4, 5), Triple(5, 12, 13), Triple(8, 15, 17))
        val (a, b, c) = triples.random(rng)
        val cosVal = b.toDouble() / c
        return MathPracticeProblem(
            question = "sinθ = ${bn(a)}/${bn(c)} হলে cosθ এর দশমিক মান কত (θ সূক্ষ্মকোণ)?",
            steps = listOf(
                "সূত্র: sin²θ + cos²θ = ১",
                "cos²θ = ১ - ${bn(a * a)}/${bn(c * c)} = ${bn(b * b)}/${bn(c * c)}",
                "cosθ = ${bn(b)}/${bn(c)} = ${fmt(cosVal)}"
            ),
            answer = fmt(cosVal),
            numericAnswer = cosVal,
            tolerance = 0.02
        )
    }

    private fun tanFromSin(rng: Random): MathPracticeProblem {
        val triples = listOf(Triple(3, 4, 5), Triple(5, 12, 13), Triple(8, 15, 17), Triple(7, 24, 25))
        val (a, b, c) = triples.random(rng)
        val tanVal = a.toDouble() / b
        return MathPracticeProblem(
            question = "sinθ = ${bn(a)}/${bn(c)} হলে tanθ এর দশমিক মান কত (θ সূক্ষ্মকোণ)?",
            steps = listOf(
                "পিথাগোরাস থেকে ভূমি = ${bn(b)} (যেহেতু ${bn(a)}² + ${bn(b)}² = ${bn(c)}²)",
                "tanθ = লম্ব / ভূমি = ${bn(a)}/${bn(b)}",
                "= ${fmt(tanVal)}"
            ),
            answer = fmt(tanVal),
            numericAnswer = tanVal,
            tolerance = 0.02
        )
    }

    // ------------------------------------------------------------------
    // পরিসংখ্যান
    // ------------------------------------------------------------------

    private fun statisticsMean(rng: Random): MathPracticeProblem {
        val values = List(5) { rng.nextInt(10, 51) }
        val mean = values.average()
        return MathPracticeProblem(
            question = "সংখ্যাগুলো: ${values.joinToString(", ") { bn(it) }}। গড় কত?",
            steps = listOf(
                "যোগফল = ${bn(values.sum())}",
                "গড় = ${bn(values.sum())} / ${bn(values.size)} = ${fmt(mean)}"
            ),
            answer = fmt(mean),
            numericAnswer = mean
        )
    }

    // ------------------------------------------------------------------
    // ক্রমিক সংখ্যা — যোগফল, গুণফল ও যোগফল থেকে নির্ণয়
    // ------------------------------------------------------------------

    /** পরপর [count] টি ক্রমিক সংখ্যা, বাংলা অঙ্কে ও কমা দিয়ে আলাদা করা। */
    private fun runOf(start: Int, count: Int): String =
        (0 until count).joinToString(", ") { bn(start + it) }

    /**
     * ২/৩/৪ টি ক্রমিক সংখ্যার যোগফল। শর্টকাট: বিজোড় পদসংখ্যায় যোগফল = মধ্যপদ ×
     * পদসংখ্যা, জোড় পদসংখ্যায় = (প্রথম + শেষ) × পদসংখ্যা ÷ ২ — একটার পর একটা যোগ করার
     * দরকার নেই।
     */
    private fun consecutiveSum(rng: Random): MathPracticeProblem {
        val count = listOf(2, 3, 4).random(rng)
        val start = rng.nextInt(6, 41)
        val numbers = (0 until count).map { start + it }
        val sum = numbers.sum()
        val steps = if (count % 2 == 1) {
            val middle = numbers[count / 2]
            listOf(
                "সূত্র: বিজোড় সংখ্যক ক্রমিক পদের যোগফল = মধ্যপদ × পদসংখ্যা",
                "পদগুলো: ${runOf(start, count)} ; মধ্যপদ = ${bn(middle)}",
                "যোগফল = ${bn(middle)} × ${bn(count)} = ${bn(sum)}"
            )
        } else {
            val last = numbers.last()
            listOf(
                "সূত্র: যোগফল = (প্রথম + শেষ) × পদসংখ্যা ÷ ২",
                "প্রথম = ${bn(start)}, শেষ = ${bn(last)}, পদসংখ্যা = ${bn(count)}",
                "যোগফল = (${bn(start)} + ${bn(last)}) × ${bn(count)} ÷ ২ = ${bn(start + last)} × ${bn(count)} ÷ ২ = ${bn(sum)}"
            )
        }
        return MathPracticeProblem(
            question = "পরপর ${bn(count)}টি ক্রমিক সংখ্যার প্রথমটি ${bn(start)} হলে, যোগফল কত?",
            steps = steps,
            answer = bn(sum),
            numericAnswer = sum.toDouble(),
            tolerance = 0.5,
            answerHint = "শুধু যোগফলটি লিখুন"
        )
    }

    /**
     * ২/৩/৪ টি ক্রমিক সংখ্যার গুণফল। ২টিতে n² + n, ৩টিতে মধ্যপদ³ - মধ্যপদ, ৪টিতে
     * (n² + ৩n + ১)² - ১ — একটার পর একটা গুণ না করেই উত্তর।
     */
    private fun consecutiveProduct(rng: Random): MathPracticeProblem {
        val count = listOf(2, 3, 4).random(rng)
        return when (count) {
            2 -> {
                val n = rng.nextInt(11, 41)
                val product = n * (n + 1)
                MathPracticeProblem(
                    question = "পরপর ২টি ক্রমিক সংখ্যার প্রথমটি ${bn(n)} হলে, গুণফল কত?",
                    steps = listOf(
                        "সূত্র: ২টি ক্রমিক সংখ্যার গুণফল = n² + n",
                        "n² + n = ${bn(n * n)} + ${bn(n)}",
                        "গুণফল = ${bn(product)}"
                    ),
                    answer = bn(product),
                    numericAnswer = product.toDouble(),
                    tolerance = 0.5,
                    answerHint = "শুধু গুণফলটি লিখুন"
                )
            }
            3 -> {
                val middle = rng.nextInt(6, 26)
                val cube = middle * middle * middle
                val product = (middle - 1) * middle * (middle + 1)
                MathPracticeProblem(
                    question = "পরপর ৩টি ক্রমিক সংখ্যার মধ্যটি ${bn(middle)} হলে, গুণফল কত?",
                    steps = listOf(
                        "সূত্র: ৩টি ক্রমিক সংখ্যার গুণফল = মধ্যপদ³ - মধ্যপদ",
                        "মধ্যপদ³ = ${bn(middle)}³ = ${bn(cube)}",
                        "গুণফল = ${bn(cube)} - ${bn(middle)} = ${bn(product)}"
                    ),
                    answer = bn(product),
                    numericAnswer = product.toDouble(),
                    tolerance = 0.5,
                    answerHint = "শুধু গুণফলটি লিখুন"
                )
            }
            else -> {
                val n = rng.nextInt(4, 16)
                val inner = n * n + 3 * n + 1
                val product = n * (n + 1) * (n + 2) * (n + 3)
                MathPracticeProblem(
                    question = "পরপর ৪টি ক্রমিক সংখ্যার প্রথমটি ${bn(n)} হলে, গুণফল কত?",
                    steps = listOf(
                        "সূত্র: ৪টি ক্রমিক সংখ্যার গুণফল = (n² + ৩n + ১)² - ১",
                        "n² + ৩n + ১ = ${bn(n * n)} + ${bn(3 * n)} + ১ = ${bn(inner)}",
                        "গুণফল = ${bn(inner)}² - ১ = ${bn(inner * inner)} - ১ = ${bn(product)}"
                    ),
                    answer = bn(product),
                    numericAnswer = product.toDouble(),
                    tolerance = 0.5,
                    answerHint = "শুধু গুণফলটি লিখুন"
                )
            }
        }
    }

    /**
     * উল্টো দিকের সমস্যা: যোগফল জানা থাকলে ক্রমিক সংখ্যাগুলো বের করা। ২টির যোগফল ২n + ১,
     * ৩টির ৩n + ৩, ৪টির ৪n + ৬ — সূত্র ধরে প্রথম সংখ্যাটি বের করলেই বাকিগুলো পাওয়া যায়।
     */
    private fun consecutiveFromSum(rng: Random): MathPracticeProblem {
        val count = listOf(2, 3, 4).random(rng)
        val start = rng.nextInt(7, 31)
        val numbers = (0 until count).map { start + it }
        val sum = numbers.sum()
        val steps = when (count) {
            2 -> listOf(
                "সূত্র: ২টি ক্রমিক সংখ্যার যোগফল = ২n + ১, তাই প্রথম = (যোগফল - ১) ÷ ২",
                "প্রথম = (${bn(sum)} - ১) ÷ ২ = ${bn(sum - 1)} ÷ ২ = ${bn(start)}",
                "সংখ্যাগুলো: ${runOf(start, count)}"
            )
            3 -> listOf(
                "সূত্র: ৩টি ক্রমিক সংখ্যার যোগফল = ৩n + ৩, তাই মধ্যপদ = যোগফল ÷ ৩",
                "মধ্যপদ = ${bn(sum)} ÷ ৩ = ${bn(start + 1)}",
                "সংখ্যাগুলো: ${runOf(start, count)}"
            )
            else -> listOf(
                "সূত্র: ৪টি ক্রমিক সংখ্যার যোগফল = ৪n + ৬, তাই প্রথম = (যোগফল - ৬) ÷ ৪",
                "প্রথম = (${bn(sum)} - ৬) ÷ ৪ = ${bn(sum - 6)} ÷ ৪ = ${bn(start)}",
                "সংখ্যাগুলো: ${runOf(start, count)}"
            )
        }
        return MathPracticeProblem(
            question = "পরপর ${bn(count)}টি ক্রমিক সংখ্যার যোগফল ${bn(sum)} হলে, সংখ্যাগুলো কত?",
            steps = steps,
            answer = runOf(start, count),
            numericAnswer = start.toDouble(),
            tolerance = 0.5,
            answerHint = "ছোট থেকে বড় ধরে সংখ্যাগুলো লিখুন"
        )
    }
}
