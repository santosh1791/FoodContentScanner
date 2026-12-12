package com.foodcontentscanner.app.data

import com.foodcontentscanner.app.model.RegulatoryCategory
import com.foodcontentscanner.app.model.RegulatoryFinding
import com.foodcontentscanner.app.model.SafetyTier
import java.util.Locale

data class CuratedIngredientProfile(
    val canonicalName: String,
    val chemicalName: String,
    val aliases: List<String>,
    val tier: SafetyTier,
    val whyGoodOrBad: String,
    val bodyBenefits: String?,
    val harmsAndRisks: String?,
    val findings: List<RegulatoryFinding> = emptyList(),
)

object IngredientKnowledgeBase {

    private object Sources {
        fun efsa(cat: RegulatoryCategory, detail: String, url: String) =
            RegulatoryFinding(cat, "European Union (EFSA)", detail, "EFSA Official Assessment", url)

        fun fda(cat: RegulatoryCategory, detail: String, url: String) =
            RegulatoryFinding(cat, "United States (FDA)", detail, "US FDA Official Notice", url)

        fun fssai(cat: RegulatoryCategory, detail: String, url: String) =
            RegulatoryFinding(cat, "India (FSSAI)", detail, "FSSAI Official Regulation", url)

        fun ukFsa(cat: RegulatoryCategory, detail: String, url: String) =
            RegulatoryFinding(cat, "United Kingdom (FSA)", detail, "UK Food Standards Agency", url)

        fun canada(cat: RegulatoryCategory, detail: String, url: String) =
            RegulatoryFinding(cat, "Canada (Health Canada)", detail, "Health Canada Official Guidance", url)

        fun fsanz(cat: RegulatoryCategory, detail: String, url: String) =
            RegulatoryFinding(cat, "Australia & New Zealand (FSANZ)", detail, "FSANZ Food Standards", url)

        fun japan(cat: RegulatoryCategory, detail: String, url: String) =
            RegulatoryFinding(cat, "Japan (MHLW)", detail, "Japan MHLW Food Safety", url)

        fun california(cat: RegulatoryCategory, detail: String, url: String) =
            RegulatoryFinding(cat, "California (OEHHA / AB 418)", detail, "California Official Notice", url)

        fun who(cat: RegulatoryCategory, authority: String, detail: String, title: String, url: String) =
            RegulatoryFinding(cat, authority, detail, title, url)

        fun switzerlandBan(detail: String) =
            RegulatoryFinding(
                RegulatoryCategory.BAN,
                "Switzerland (FSVO)",
                detail,
                "Swiss FSVO Food Safety",
                "https://www.blv.admin.ch/blv/en/home/lebensmittel-und-ernaehrung/lebensmittelsicherheit/stoffe-im-fokus/zusatzstoffe.html",
            )

        fun singaporeBan(detail: String) =
            RegulatoryFinding(
                RegulatoryCategory.BAN,
                "Singapore (SFA)",
                detail,
                "Singapore Food Agency",
                "https://www.sfa.gov.sg/food-information/food-additives/food-additives-in-singapore",
            )
    }

    private val profiles: List<CuratedIngredientProfile> = listOf(
        // ==================== DEEP RED: DO NOT EAT AT ALL ====================
        CuratedIngredientProfile(
            canonicalName = "Potassium Bromate",
            chemicalName = "Potassium bromate (KBrO₃) • E924 / INS 924",
            aliases = listOf("potassium bromate", "e924", "ins 924", "924", "bromate"),
            tier = SafetyTier.DEEP_RED,
            whyGoodOrBad = "Classified as a possible human carcinogen (IARC Group 2B) with documented DNA damage and kidney toxicity.",
            bodyBenefits = null,
            harmsAndRisks = "Causes oxidative DNA damage, thyroid disruption, and kidney/nervous system toxicity in animal studies; residual bromate can survive baking.",
            findings = listOf(
                Sources.fssai(RegulatoryCategory.BAN, "Banned as a flour/bread additive across India since 2016", "https://www.fssai.gov.in/upload/uploadfiles/files/Notification_Potassium_Bromate_21_06_2016.pdf"),
                Sources.efsa(RegulatoryCategory.BAN, "Prohibited in food across the European Union", "https://food.ec.europa.eu/safety/food-improvement-agents/additives_en"),
                Sources.ukFsa(RegulatoryCategory.BAN, "Banned as a flour treatment agent in the UK", "https://www.food.gov.uk/business-guidance/approved-additives-and-e-numbers"),
                Sources.canada(RegulatoryCategory.BAN, "Removed from Canada's permitted food additives list", "https://www.canada.ca/en/health-canada/services/food-nutrition/food-safety/food-additives/lists-permitted.html"),
                Sources.fsanz(RegulatoryCategory.BAN, "Not permitted as a food additive in Australia & New Zealand", "https://www.foodstandards.gov.au/consumer/additives"),
                Sources.california(RegulatoryCategory.BAN, "Banned in food under California Food Safety Act (AB 418)", "https://leginfo.legislature.ca.gov/faces/billNavClient.xhtml?bill_id=202320240AB418"),
            ),
        ),
        CuratedIngredientProfile(
            canonicalName = "Titanium Dioxide",
            chemicalName = "Titanium(IV) dioxide (TiO₂) • E171 / INS 171",
            aliases = listOf("titanium dioxide", "e171", "ins 171", "171", "ci 77891"),
            tier = SafetyTier.DEEP_RED,
            whyGoodOrBad = "No nutritional value; nanoparticles accumulate in tissues and cannot be cleared of genotoxicity concerns.",
            bodyBenefits = null,
            harmsAndRisks = "EFSA concluded E171 can no longer be considered safe as a food additive due to potential DNA strand breakage and gut inflammation.",
            findings = listOf(
                Sources.efsa(RegulatoryCategory.BAN, "Banned in all foods across the EU (Regulation 2022/63) after EFSA safety re-evaluation", "https://www.efsa.europa.eu/en/news/titanium-dioxide-e171-no-longer-considered-safe-when-used-food-additive"),
                Sources.switzerlandBan("Banned in foods in Switzerland following EU Regulation 2022/63"),
                RegulatoryFinding(
                    RegulatoryCategory.BAN,
                    "Saudi Arabia (SFDA)",
                    "Prohibited Titanium Dioxide (E171) as a food additive",
                    "Saudi FDA Food Additives Notice",
                    "https://www.sfda.gov.sa/en",
                ),
                Sources.fda(RegulatoryCategory.RECOMMENDATION, "Currently permitted in US with color-additive cap (max 1% by weight); consumer advocacy petitions under review", "https://www.fda.gov/industry/color-additive-inventories/summary-color-additives-use-united-states-foods-drugs-cosmetics-and-medical-devices"),
            ),
        ),
        CuratedIngredientProfile(
            canonicalName = "Brominated Vegetable Oil (BVO)",
            chemicalName = "Brominated triglycerides • E443 / INS 443",
            aliases = listOf("brominated vegetable oil", "bvo", "e443", "ins 443", "443"),
            tier = SafetyTier.DEEP_RED,
            whyGoodOrBad = "Bromine accumulates in fatty tissues and causes thyroid, neurological, and organ toxicity.",
            bodyBenefits = null,
            harmsAndRisks = "Linked to thyroid hormone disruption, memory loss, nerve disorders, and heart/liver tissue lesions.",
            findings = listOf(
                Sources.fda(RegulatoryCategory.BAN, "Revoked food authorization across the US (effective 2024)", "https://www.fda.gov/food/food-additives-petitions/brominated-vegetable-oil-bvo"),
                Sources.efsa(RegulatoryCategory.BAN, "Not authorized as a food additive in the European Union", "https://food.ec.europa.eu/safety/food-improvement-agents/additives_en"),
                Sources.ukFsa(RegulatoryCategory.BAN, "Prohibited in food and beverages in the UK", "https://www.food.gov.uk/business-guidance/approved-additives-and-e-numbers"),
                Sources.japan(RegulatoryCategory.BAN, "Banned as a food additive in Japan", "https://www.mhlw.go.jp/english/topics/foodsafety/foodadditives/index.html"),
                Sources.fssai(RegulatoryCategory.BAN, "Not permitted in beverages under FSSAI Food Additive Regulations", "https://www.fssai.gov.in/"),
            ),
        ),
        CuratedIngredientProfile(
            canonicalName = "Azodicarbonamide (ADA)",
            chemicalName = "1,1'-Azobis(formamide) • E927a / INS 927a",
            aliases = listOf("azodicarbonamide", "e927a", "ins 927a", "927a"),
            tier = SafetyTier.DEEP_RED,
            whyGoodOrBad = "Industrial foaming agent whose breakdown products (semicarbazide and urethane) are carcinogenic.",
            bodyBenefits = null,
            harmsAndRisks = "Breaks down during baking into urethane (a recognized carcinogen) and semicarbazide; can trigger respiratory sensitization and asthma.",
            findings = listOf(
                Sources.efsa(RegulatoryCategory.BAN, "Banned as a flour treatment agent in the European Union", "https://food.ec.europa.eu/safety/food-improvement-agents/additives_en"),
                Sources.ukFsa(RegulatoryCategory.BAN, "Prohibited in food in the United Kingdom", "https://www.food.gov.uk/business-guidance/approved-additives-and-e-numbers"),
                Sources.fsanz(RegulatoryCategory.BAN, "Not permitted in food in Australia & New Zealand", "https://www.foodstandards.gov.au/consumer/additives"),
                Sources.singaporeBan("Prohibited as a food additive in Singapore"),
                Sources.fda(RegulatoryCategory.RESTRICTION, "Permitted in US bread dough strictly up to 45 ppm", "https://www.accessdata.fda.gov/scripts/cdrh/cfdocs/cfcfr/CFRSearch.cfm?fr=172.806"),
            ),
        ),
        CuratedIngredientProfile(
            canonicalName = "Erythrosine (Red No. 3)",
            chemicalName = "2,4,5,7-Tetraiodofluorescein disodium • E127 / INS 127",
            aliases = listOf("erythrosine", "red 3", "red no. 3", "fd&c red no. 3", "e127", "ins 127", "127"),
            tier = SafetyTier.DEEP_RED,
            whyGoodOrBad = "Synthetic iodine-containing dye linked to thyroid tumors in animal studies and behavioral issues in children.",
            bodyBenefits = null,
            harmsAndRisks = "Disrupts thyroid hormone signaling and induced thyroid carcinogenesis in high-dose animal bioassays.",
            findings = listOf(
                Sources.fda(RegulatoryCategory.BAN, "Revoked authorization in food & ingested drugs (US FDA 2025 order)", "https://www.fda.gov/food/hfp-constituent-updates/fda-revoke-authorization-use-red-no-3-food-and-ingested-drugs"),
                Sources.california(RegulatoryCategory.BAN, "Banned in food under California Food Safety Act (AB 418)", "https://leginfo.legislature.ca.gov/faces/billNavClient.xhtml?bill_id=202320240AB418"),
                Sources.efsa(RegulatoryCategory.RESTRICTION, "Strictly restricted in the EU (permitted only in cocktail/candied cherries)", "https://www.efsa.europa.eu/en/efsajournal/pub/1854"),
            ),
        ),
        CuratedIngredientProfile(
            canonicalName = "Partially Hydrogenated Oil (Trans Fat)",
            chemicalName = "Industrial trans-fatty acids (elaidic acid)",
            aliases = listOf("partially hydrogenated", "trans fat", "hydrogenated vegetable oil", "hydrogenated palm", "vanaspati"),
            tier = SafetyTier.DEEP_RED,
            whyGoodOrBad = "Industrial trans fats have zero safe intake level and sharply raise heart attack and stroke risk.",
            bodyBenefits = null,
            harmsAndRisks = "Simultaneously raises LDL (bad) cholesterol, lowers HDL (good) cholesterol, promotes systemic inflammation, and drives coronary artery disease.",
            findings = listOf(
                Sources.fda(RegulatoryCategory.BAN, "Revoked GRAS status for Partially Hydrogenated Oils across the US", "https://www.fda.gov/food/food-additives-petitions/trans-fat"),
                Sources.canada(RegulatoryCategory.BAN, "Banned partially hydrogenated oils in all foods sold in Canada", "https://www.canada.ca/en/health-canada/services/food-nutrition/healthy-eating/trans-fat.html"),
                Sources.efsa(RegulatoryCategory.RESTRICTION, "Legal cap of max 2g industrial trans fat per 100g fat across the EU", "https://food.ec.europa.eu/safety/labelling-and-nutrition/trans-fat-food_en"),
                Sources.fssai(RegulatoryCategory.RESTRICTION, "Strict 2% industrial trans fat legal cap enforced by FSSAI in India", "https://www.fssai.gov.in/"),
                Sources.who(RegulatoryCategory.RECOMMENDATION, "WHO (REPLACE Initiative)", "Recommends eliminating industrial trans fats and keeping total trans fat below 1% of daily energy", "WHO Trans Fat Elimination", "https://www.who.int/teams/nutrition-and-food-safety/replace-trans-fat"),
            ),
        ),
        CuratedIngredientProfile(
            canonicalName = "Propylparaben",
            chemicalName = "Propyl 4-hydroxybenzoate • E216 / INS 216",
            aliases = listOf("propylparaben", "e216", "ins 216", "216"),
            tier = SafetyTier.DEEP_RED,
            whyGoodOrBad = "Endocrine-disrupting synthetic preservative banned from food in major jurisdictions.",
            bodyBenefits = null,
            harmsAndRisks = "Mimics estrogen, disrupts reproductive hormone signaling, and reduces sperm count in animal studies.",
            findings = listOf(
                Sources.efsa(RegulatoryCategory.BAN, "Removed from EU approved food additive list (E216 banned)", "https://www.efsa.europa.eu/en/efsajournal/pub/83"),
                Sources.california(RegulatoryCategory.BAN, "Banned in food under California Food Safety Act (AB 418)", "https://leginfo.legislature.ca.gov/faces/billNavClient.xhtml?bill_id=202320240AB418"),
                Sources.ukFsa(RegulatoryCategory.BAN, "Not approved as a food preservative in the UK", "https://www.food.gov.uk/business-guidance/approved-additives-and-e-numbers"),
            ),
        ),
        CuratedIngredientProfile(
            canonicalName = "Sodium Cyclamate",
            chemicalName = "Sodium N-cyclohexylsulfamate • E952 / INS 952",
            aliases = listOf("cyclamate", "e952", "ins 952", "952"),
            tier = SafetyTier.DEEP_RED,
            whyGoodOrBad = "Artificial sweetener banned in the US after bladder tumor findings with its metabolite cyclohexylamine.",
            bodyBenefits = null,
            harmsAndRisks = "Gut bacteria can convert cyclamate into cyclohexylamine, associated with testicular and bladder toxicity in animal models.",
            findings = listOf(
                Sources.fda(RegulatoryCategory.BAN, "Banned in all food and beverages in the US since 1969", "https://www.fda.gov/food/food-additives-petitions/high-intensity-sweeteners"),
                Sources.japan(RegulatoryCategory.BAN, "Prohibited as a food additive in Japan", "https://www.mhlw.go.jp/english/topics/foodsafety/foodadditives/index.html"),
                Sources.efsa(RegulatoryCategory.RESTRICTION, "Restricted to specific low-calorie drinks/tabletop sweeteners with lowered ADI (7 mg/kg) in EU", "https://www.efsa.europa.eu/en/efsajournal/pub/4151"),
            ),
        ),
        CuratedIngredientProfile(
            canonicalName = "Potassium Iodate",
            chemicalName = "Potassium iodate (KIO₃) • E917",
            aliases = listOf("potassium iodate", "e917", "ins 917"),
            tier = SafetyTier.DEEP_RED,
            whyGoodOrBad = "Flour improver banned in the EU and Australia due to excess iodine and thyroid toxicity concerns.",
            bodyBenefits = null,
            harmsAndRisks = "Can cause thyroid dysfunction and oxidative stress when used as a dough conditioner in baked goods.",
            findings = listOf(
                Sources.efsa(RegulatoryCategory.BAN, "Prohibited as a flour treatment agent in the European Union", "https://food.ec.europa.eu/safety/food-improvement-agents/additives_en"),
                Sources.ukFsa(RegulatoryCategory.BAN, "Banned as a bread additive in the UK", "https://www.food.gov.uk/business-guidance/approved-additives-and-e-numbers"),
                Sources.fsanz(RegulatoryCategory.BAN, "Not permitted as a flour improver in Australia & New Zealand", "https://www.foodstandards.gov.au/consumer/additives"),
            ),
        ),

        // ==================== RED: BAD TO EAT ====================
        CuratedIngredientProfile(
            canonicalName = "Monosodium Glutamate (MSG)",
            chemicalName = "Sodium (2S)-2-amino-5-hydroxy-5-oxopentanoate • E621 / INS 621",
            aliases = listOf("monosodium glutamate", "msg", "e621", "ins 621", "621"),
            tier = SafetyTier.RED,
            whyGoodOrBad = "Ultra-processed flavor enhancer engineered to trigger hyper-palatability and overeating.",
            bodyBenefits = null,
            harmsAndRisks = "Drives excessive sodium & calorie intake; can trigger headaches, flushing, palpitations, or nausea in sensitive individuals.",
            findings = listOf(
                Sources.efsa(RegulatoryCategory.RESTRICTION, "Not allowed in infant/baby foods; group Acceptable Daily Intake capped at 30 mg/kg bw/day in EU", "https://www.efsa.europa.eu/en/efsajournal/pub/4910"),
                Sources.fssai(RegulatoryCategory.RESTRICTION, "Prohibited in infant foods and subject to mandatory labeling rules in India", "https://www.fssai.gov.in/"),
                Sources.fda(RegulatoryCategory.RECOMMENDATION, "Recognized as GRAS in US, but recommends clear ingredient labeling and mindful intake for sensitive consumers", "https://www.fda.gov/food/food-additives-petitions/questions-and-answers-monosodium-glutamate-msg"),
            ),
        ),
        CuratedIngredientProfile(
            canonicalName = "Disodium Guanylate",
            chemicalName = "Disodium 5'-guanylate • E627 / INS 627",
            aliases = listOf("disodium guanylate", "e627", "ins 627", "627"),
            tier = SafetyTier.RED,
            whyGoodOrBad = "Synthetic nucleotide flavor enhancer typically paired with glutamates to intensify savory snack cravings.",
            bodyBenefits = null,
            harmsAndRisks = "Purine-derived additive unsuitable for people with gout or elevated uric acid; banned in infant foods and promotes overconsumption.",
            findings = listOf(
                Sources.efsa(RegulatoryCategory.RESTRICTION, "Prohibited in foods for infants and young children across the EU", "https://food.ec.europa.eu/safety/food-improvement-agents/additives_en"),
                Sources.fsanz(RegulatoryCategory.RESTRICTION, "Not permitted in infant foods in Australia & New Zealand", "https://www.foodstandards.gov.au/consumer/additives"),
                Sources.efsa(RegulatoryCategory.RECOMMENDATION, "Avoid or minimize if managing gout, kidney stones, or high uric acid due to purine metabolism", "https://food.ec.europa.eu/safety/food-improvement-agents/additives_en"),
            ),
        ),
        CuratedIngredientProfile(
            canonicalName = "Disodium Inosinate",
            chemicalName = "Disodium 5'-inosinate • E631 / INS 631",
            aliases = listOf("disodium inosinate", "e631", "ins 631", "631"),
            tier = SafetyTier.RED,
            whyGoodOrBad = "Synthetic umami enhancer commonly used in chips and instant noodles to mask low-quality ingredients.",
            bodyBenefits = null,
            harmsAndRisks = "Metabolizes into purines (avoid in gout/hyperuricemia); drives hyper-palatable snacking and often derived from animal or bacterial fermentation.",
            findings = listOf(
                Sources.efsa(RegulatoryCategory.RESTRICTION, "Prohibited in foods for infants and young children across the EU", "https://food.ec.europa.eu/safety/food-improvement-agents/additives_en"),
                Sources.fsanz(RegulatoryCategory.RESTRICTION, "Not permitted in infant foods in Australia & New Zealand", "https://www.foodstandards.gov.au/consumer/additives"),
                Sources.efsa(RegulatoryCategory.RECOMMENDATION, "Limit intake if sensitive to glutamates/purines or reducing ultra-processed snacks", "https://food.ec.europa.eu/safety/food-improvement-agents/additives_en"),
            ),
        ),
        CuratedIngredientProfile(
            canonicalName = "TBHQ (Tertiary Butylhydroquinone)",
            chemicalName = "2-(1,1-Dimethylethyl)-1,4-benzenediol • E319 / INS 319",
            aliases = listOf("tbhq", "tertiary butylhydroquinone", "e319", "ins 319", "319"),
            tier = SafetyTier.RED,
            whyGoodOrBad = "Petroleum-derived synthetic antioxidant used to extend shelf life of fried snacks and oils.",
            bodyBenefits = null,
            harmsAndRisks = "Linked in studies to immune cell disruption, DNA/cellular stress at high exposures, and vision/neurological irritation.",
            findings = listOf(
                Sources.japan(RegulatoryCategory.BAN, "Not approved as a food additive in Japan", "https://www.mhlw.go.jp/english/topics/foodsafety/foodadditives/index.html"),
                Sources.efsa(RegulatoryCategory.RESTRICTION, "Strict 200 mg/kg oil cap and excluded from infant foods in EU (ADI 0.7 mg/kg bw)", "https://www.efsa.europa.eu/en/efsajournal/pub/84"),
                Sources.fda(RegulatoryCategory.RESTRICTION, "Legally capped at max 0.02% of oil/fat content under US 21 CFR 172.185", "https://www.accessdata.fda.gov/scripts/cdrh/cfdocs/cfcfr/CFRSearch.cfm?fr=172.185"),
                Sources.efsa(RegulatoryCategory.RECOMMENDATION, "Minimize frequent fried snack intake to stay well below the daily 0.7 mg/kg limit", "https://www.efsa.europa.eu/en/efsajournal/pub/84"),
            ),
        ),
        CuratedIngredientProfile(
            canonicalName = "BHA (Butylated Hydroxyanisole)",
            chemicalName = "2/3-tert-Butyl-4-hydroxyanisole • E320 / INS 320",
            aliases = listOf("bha", "butylated hydroxyanisole", "e320", "ins 320", "320"),
            tier = SafetyTier.RED,
            whyGoodOrBad = "Synthetic preservative classified as 'reasonably anticipated to be a human carcinogen' by the US National Toxicology Program.",
            bodyBenefits = null,
            harmsAndRisks = "Endocrine disruption and forestomach tumors in rodent studies; California Prop 65 listed carcinogen.",
            findings = listOf(
                Sources.california(RegulatoryCategory.RESTRICTION, "Listed under California Proposition 65 requiring cancer warning above safe harbor limit", "https://oehha.ca.gov/proposition-65/chemicals/butylated-hydroxyanisole-bha"),
                Sources.efsa(RegulatoryCategory.RESTRICTION, "Prohibited in infant foods and tightly restricted by food category in EU", "https://www.efsa.europa.eu/en/efsajournal/pub/2392"),
                Sources.japan(RegulatoryCategory.RESTRICTION, "Restricted strictly to palm/palm kernel oils and butter in Japan", "https://www.mhlw.go.jp/english/topics/foodsafety/foodadditives/index.html"),
            ),
        ),
        CuratedIngredientProfile(
            canonicalName = "BHT (Butylated Hydroxytoluene)",
            chemicalName = "2,6-Di-tert-butyl-4-methylphenol • E321 / INS 321",
            aliases = listOf("bht", "butylated hydroxytoluene", "e321", "ins 321", "321"),
            tier = SafetyTier.RED,
            whyGoodOrBad = "Synthetic antioxidant derived from toluene; potential endocrine and liver stressor.",
            bodyBenefits = null,
            harmsAndRisks = "High doses caused liver, thyroid, and kidney stress in animal bioassays; linked to hyperactivity in sensitive children.",
            findings = listOf(
                Sources.efsa(RegulatoryCategory.RESTRICTION, "Excluded from infant foods and capped with strict ADI (0.25 mg/kg bw) in EU", "https://www.efsa.europa.eu/en/efsajournal/pub/2588"),
                Sources.japan(RegulatoryCategory.RESTRICTION, "Strictly limited to specific fats and fish oils in Japan", "https://www.mhlw.go.jp/english/topics/foodsafety/foodadditives/index.html"),
            ),
        ),
        CuratedIngredientProfile(
            canonicalName = "Tartrazine (Yellow 5)",
            chemicalName = "Trisodium azo dye • E102 / INS 102",
            aliases = listOf("tartrazine", "yellow 5", "fd&c yellow 5", "e102", "ins 102", "102"),
            tier = SafetyTier.RED,
            whyGoodOrBad = "Synthetic azo dye linked to childhood hyperactivity, allergic urticaria, and asthma flare-ups.",
            bodyBenefits = null,
            harmsAndRisks = "Coal-tar/petroleum azo dye associated with behavioral hyperactivity in children and aspirin-cross-reactive hives.",
            findings = listOf(
                Sources.efsa(RegulatoryCategory.RESTRICTION, "Mandatory EU warning label: 'May have an adverse effect on activity and attention in children'", "https://www.efsa.europa.eu/en/efsajournal/pub/1331"),
                Sources.ukFsa(RegulatoryCategory.RESTRICTION, "Mandatory Southampton-Six hyperactivity warning label in the UK", "https://www.food.gov.uk/business-guidance/food-colours-and-hyperactivity"),
                Sources.ukFsa(RegulatoryCategory.RECOMMENDATION, "UK FSA advises avoiding Tartrazine for children showing signs of hyperactivity/ADHD", "https://www.food.gov.uk/business-guidance/food-colours-and-hyperactivity"),
            ),
        ),
        CuratedIngredientProfile(
            canonicalName = "Sunset Yellow FCF (Yellow 6)",
            chemicalName = "Disodium azo naphthalenesulfonate • E110 / INS 110",
            aliases = listOf("sunset yellow", "yellow 6", "fd&c yellow 6", "e110", "ins 110", "110"),
            tier = SafetyTier.RED,
            whyGoodOrBad = "Synthetic azo food coloring associated with behavioral effects and allergic sensitivity.",
            bodyBenefits = null,
            harmsAndRisks = "Can trigger histamine-like allergy symptoms, stomach upset, and hyperactivity in children.",
            findings = listOf(
                Sources.efsa(RegulatoryCategory.RESTRICTION, "Mandatory EU hyperactivity warning label & lowered ADI (4 mg/kg bw)", "https://www.efsa.europa.eu/en/efsajournal/pub/3765"),
                Sources.ukFsa(RegulatoryCategory.RESTRICTION, "Mandatory UK warning label on foods containing E110", "https://www.food.gov.uk/business-guidance/food-colours-and-hyperactivity"),
                Sources.ukFsa(RegulatoryCategory.RECOMMENDATION, "Advised to minimize in children's snacks and beverages", "https://www.food.gov.uk/business-guidance/food-colours-and-hyperactivity"),
            ),
        ),
        CuratedIngredientProfile(
            canonicalName = "Allura Red AC (Red 40)",
            chemicalName = "Disodium azo naphthalenesulfonate • E129 / INS 129",
            aliases = listOf("allura red", "red 40", "fd&c red 40", "e129", "ins 129", "129"),
            tier = SafetyTier.RED,
            whyGoodOrBad = "Widely used petroleum-derived red dye linked to gut inflammation in animal studies and hyperactivity.",
            bodyBenefits = null,
            harmsAndRisks = "May aggravate ADHD/hyperactivity symptoms in sensitive children and promote intestinal inflammation in experimental models.",
            findings = listOf(
                Sources.efsa(RegulatoryCategory.RESTRICTION, "Mandatory EU warning label: 'May have an adverse effect on activity and attention in children'", "https://www.efsa.europa.eu/en/efsajournal/pub/1327"),
                Sources.ukFsa(RegulatoryCategory.RESTRICTION, "Mandatory UK hyperactivity warning label on products with E129", "https://www.food.gov.uk/business-guidance/food-colours-and-hyperactivity"),
                Sources.ukFsa(RegulatoryCategory.RECOMMENDATION, "Recommended to prefer naturally colored foods, especially for children", "https://www.food.gov.uk/business-guidance/food-colours-and-hyperactivity"),
            ),
        ),
        CuratedIngredientProfile(
            canonicalName = "Brilliant Blue FCF (Blue 1)",
            chemicalName = "Disodium triphenylmethane sulfonate • E133 / INS 133",
            aliases = listOf("brilliant blue", "blue 1", "fd&c blue 1", "e133", "ins 133", "133"),
            tier = SafetyTier.RED,
            whyGoodOrBad = "Synthetic triphenylmethane dye with zero nutritional value and hypersensitivity concerns.",
            bodyBenefits = null,
            harmsAndRisks = "Rarely absorbed well; linked to allergic reactions and potential neurotoxicity if gut barrier is compromised.",
            findings = listOf(
                Sources.efsa(RegulatoryCategory.RESTRICTION, "Excluded from infant foods and capped under EU colour rules", "https://www.efsa.europa.eu/en/efsajournal/pub/1853"),
                Sources.fssai(RegulatoryCategory.RESTRICTION, "Restricted to max 100 ppm in permitted food categories in India", "https://www.fssai.gov.in/"),
            ),
        ),
        CuratedIngredientProfile(
            canonicalName = "Caramel Colour IV (Ammonia-Sulfite)",
            chemicalName = "Sulfite ammonia caramel • E150d / INS 150d",
            aliases = listOf("caramel colour", "caramel color", "150d", "e150d", "ins 150d", "150c", "e150c"),
            tier = SafetyTier.RED,
            whyGoodOrBad = "Chemically processed dark coloring that can contain 4-methylimidazole (4-MEI), a possible carcinogen.",
            bodyBenefits = null,
            harmsAndRisks = "Byproduct 4-MEI caused lung tumors in rodent studies; strictly capped under California Proposition 65.",
            findings = listOf(
                Sources.california(RegulatoryCategory.RESTRICTION, "4-Methylimidazole (4-MEI) byproduct listed under California Prop 65 threshold", "https://oehha.ca.gov/proposition-65/chemicals/4-methylimidazole"),
                Sources.efsa(RegulatoryCategory.RESTRICTION, "EU legal purity limits set on 4-MEI in Class III & IV caramel colours", "https://www.efsa.europa.eu/en/efsajournal/pub/2004"),
            ),
        ),
        CuratedIngredientProfile(
            canonicalName = "Sodium Benzoate",
            chemicalName = "Sodium benzoate (C₇H₅NaO₂) • E211 / INS 211",
            aliases = listOf("sodium benzoate", "e211", "ins 211", "211", "potassium benzoate", "e212"),
            tier = SafetyTier.RED,
            whyGoodOrBad = "Synthetic preservative that can react with Vitamin C (ascorbic acid) to form benzene, a known carcinogen.",
            bodyBenefits = null,
            harmsAndRisks = "Potential benzene formation in acidic drinks with Vitamin C; associated with hyperactivity in the UK Southampton study.",
            findings = listOf(
                Sources.efsa(RegulatoryCategory.RESTRICTION, "Prohibited in infant foods and capped under EU preservative limits", "https://www.efsa.europa.eu/en/efsajournal/pub/4433"),
                Sources.fda(RegulatoryCategory.RECOMMENDATION, "FDA advises avoiding co-formulation with ascorbic acid where benzene can form in drinks", "https://www.fda.gov/food/environmental-contaminants-food/questions-and-answers-occurrence-benzene-soft-drinks-and-other-beverages"),
            ),
        ),
        CuratedIngredientProfile(
            canonicalName = "Sodium Nitrite",
            chemicalName = "Sodium nitrite (NaNO₂) • E250 / INS 250",
            aliases = listOf("sodium nitrite", "e250", "ins 250", "250", "sodium nitrate", "e251"),
            tier = SafetyTier.RED,
            whyGoodOrBad = "Curing preservative that forms carcinogenic nitrosamines when cooked at high heat or in stomach acid.",
            bodyBenefits = null,
            harmsAndRisks = "Processed meats preserved with nitrites are classified by WHO/IARC as Group 1 carcinogens (colorectal cancer risk).",
            findings = listOf(
                Sources.efsa(RegulatoryCategory.RESTRICTION, "EU lowered maximum legal nitrite limits in 2023 due to nitrosamine cancer risks", "https://www.efsa.europa.eu/en/news/nitrosamines-food-raise-health-concern"),
                Sources.who(RegulatoryCategory.RECOMMENDATION, "WHO / IARC", "Recommends limiting processed meats containing nitrites (Group 1 carcinogen classification)", "WHO IARC Processed Meat Q&A", "https://www.who.int/news-room/questions-and-answers/item/cancer-carcinogenicity-of-the-consumption-of-red-meat-and-processed-meat"),
            ),
        ),
        CuratedIngredientProfile(
            canonicalName = "Aspartame",
            chemicalName = "N-(L-α-Aspartyl)-L-phenylalanine, 1-methyl ester • E951 / INS 951",
            aliases = listOf("aspartame", "e951", "ins 951", "951"),
            tier = SafetyTier.RED,
            whyGoodOrBad = "Artificial sweetener classified by WHO/IARC (2023) as 'possibly carcinogenic to humans' (Group 2B).",
            bodyBenefits = null,
            harmsAndRisks = "Dangerous for phenylketonuria (PKU); breaks down into methanol and phenylalanine; may disrupt glucose tolerance.",
            findings = listOf(
                Sources.efsa(RegulatoryCategory.RESTRICTION, "Mandatory PKU warning label ('contains a source of phenylalanine') & excluded from infant foods", "https://www.efsa.europa.eu/en/topics/topic/aspartame"),
                Sources.who(RegulatoryCategory.RECOMMENDATION, "WHO / IARC (Group 2B)", "Classified as possibly carcinogenic (2B); WHO advises keeping non-sugar sweetener use low rather than relying on it for weight control", "WHO Aspartame Hazard Assessment", "https://www.who.int/news/item/14-07-2023-aspartame-hazard-and-risk-assessment-results-released"),
            ),
        ),
        CuratedIngredientProfile(
            canonicalName = "Acesulfame Potassium (Ace-K)",
            chemicalName = "Potassium 6-methyl-2,2-dioxo-2H-1,2λ⁶,3-oxathiazin-4-olate • E950 / INS 950",
            aliases = listOf("acesulfame", "ace-k", "e950", "ins 950", "950"),
            tier = SafetyTier.RED,
            whyGoodOrBad = "Synthetic zero-calorie sweetener linked to gut microbiome shifts and insulin signaling disturbance.",
            bodyBenefits = null,
            harmsAndRisks = "Not metabolized cleanly; can impair gut barrier bacteria and trigger sweet-receptor metabolic confusion.",
            findings = listOf(
                Sources.efsa(RegulatoryCategory.RESTRICTION, "Prohibited in foods for infants and young children in the EU", "https://food.ec.europa.eu/safety/food-improvement-agents/additives_en"),
                Sources.who(RegulatoryCategory.RECOMMENDATION, "WHO Sugar Substitutes Guideline", "WHO suggests avoiding non-sugar sweeteners for long-term weight control", "WHO NSS Guideline", "https://www.who.int/publications/i/item/9789240073616"),
            ),
        ),
        CuratedIngredientProfile(
            canonicalName = "Sucralose",
            chemicalName = "1,6-Dichloro-1,6-dideoxy-β-D-fructofuranosyl-4-chloro-4-deoxy-α-D-galactopyranoside • E955 / INS 955",
            aliases = listOf("sucralose", "e955", "ins 955", "955"),
            tier = SafetyTier.RED,
            whyGoodOrBad = "Chlorinated artificial sugar substitute that alters gut microbiota and forms toxic chloropropanols when heated.",
            bodyBenefits = null,
            harmsAndRisks = "Reduces beneficial gut bifidobacteria; heating sucralose above 120°C generates potentially carcinogenic chlorinated compounds.",
            findings = listOf(
                Sources.efsa(RegulatoryCategory.RESTRICTION, "Prohibited in infant foods across the EU", "https://food.ec.europa.eu/safety/food-improvement-agents/additives_en"),
                Sources.who(RegulatoryCategory.RECOMMENDATION, "WHO Sugar Substitutes Guideline", "WHO advises limiting non-sugar sweeteners and avoiding high-heat cooking with sucralose", "WHO NSS Guideline", "https://www.who.int/publications/i/item/9789240073616"),
            ),
        ),
        CuratedIngredientProfile(
            canonicalName = "High Fructose Corn Syrup (HFCS)",
            chemicalName = "Glucose-fructose syrup",
            aliases = listOf("high fructose corn syrup", "hfcs", "glucose-fructose", "liquid glucose", "invert sugar syrup"),
            tier = SafetyTier.RED,
            whyGoodOrBad = "Concentrated industrial sugar driving fatty liver disease, insulin resistance, and visceral obesity.",
            bodyBenefits = null,
            harmsAndRisks = "Free fructose is metabolized almost exclusively in the liver, raising triglycerides, uric acid, and non-alcoholic fatty liver risk.",
            findings = listOf(
                Sources.efsa(RegulatoryCategory.RECOMMENDATION, "EFSA advises keeping added and free sugars as low as possible in the diet", "https://www.efsa.europa.eu/en/news/added-and-free-sugars-should-be-low-possible"),
                Sources.who(RegulatoryCategory.RECOMMENDATION, "WHO Free Sugars Guideline", "WHO recommends limiting free sugars to less than 10% (ideally < 5%) of total daily energy", "WHO Sugars Guideline", "https://www.who.int/publications/i/item/9789241549028"),
            ),
        ),
        CuratedIngredientProfile(
            canonicalName = "Carrageenan",
            chemicalName = "Sulfated galactose polysaccharide • E407 / INS 407",
            aliases = listOf("carrageenan", "e407", "ins 407", "407"),
            tier = SafetyTier.RED,
            whyGoodOrBad = "Thickener associated with intestinal mucosal irritation and inflammation in sensitive individuals.",
            bodyBenefits = null,
            harmsAndRisks = "Degraded carrageenan (poligeenan) is inflammatory; food-grade carrageenan is restricted in infant formula due to gut concerns.",
            findings = listOf(
                Sources.efsa(RegulatoryCategory.RESTRICTION, "Prohibited in infant formula across the European Union", "https://www.efsa.europa.eu/en/efsajournal/pub/5238"),
            ),
        ),
        CuratedIngredientProfile(
            canonicalName = "Artificial Flavouring Substances",
            chemicalName = "Synthetic aroma esters / aldehydes / ketones",
            aliases = listOf("artificial flavour", "artificial flavor", "artificial flavouring", "artificial flavoring"),
            tier = SafetyTier.RED,
            whyGoodOrBad = "Undisclosed blend of petrochemical/synthetic aroma chemicals used to simulate real food.",
            bodyBenefits = null,
            harmsAndRisks = "Opaque formulation hides exact compounds; engineered to override natural satiety cues and encourage ultra-processed overeating.",
            findings = listOf(
                Sources.fda(RegulatoryCategory.BAN, "Specific synthetic flavor chemicals (e.g. benzophenone, styrene, myrcene) banned by US FDA", "https://www.fda.gov/food/food-additives-petitions/fda-removes-7-synthetic-flavoring-substances-food-additives-list"),
                Sources.fda(RegulatoryCategory.RECOMMENDATION, "Prefer foods flavored with real whole spices and natural extracts over unspecified synthetic flavors", "https://www.fda.gov/food/food-additives-petitions/fda-removes-7-synthetic-flavoring-substances-food-additives-list"),
            ),
        ),

        // ==================== ORANGE: GOOD TO EAT, BAD TO EAT MORE ====================
        CuratedIngredientProfile(
            canonicalName = "Sugar / Sucrose",
            chemicalName = "α-D-Glucopyranosyl-(1→2)-β-D-fructofuranoside",
            aliases = listOf("sugar", "cane sugar", "sucrose", "dextrose", "glucose", "fructose"),
            tier = SafetyTier.ORANGE,
            whyGoodOrBad = "Provides quick energy in small amounts, but excess intake causes blood sugar spikes, weight gain, and diabetes.",
            bodyBenefits = "Rapidly supplies glucose fuel for brain and muscle activity during short bursts of exertion.",
            harmsAndRisks = "Frequent or high intake drives dental caries, insulin resistance, fatty liver, and chronic inflammation.",
            findings = listOf(
                Sources.who(RegulatoryCategory.RECOMMENDATION, "WHO Free Sugars Guideline", "Recommends reducing free sugars below 10% (ideally < 5%, ~25g/day) of total energy intake", "WHO Sugars Guideline", "https://www.who.int/publications/i/item/9789241549028"),
                Sources.efsa(RegulatoryCategory.RECOMMENDATION, "Advises keeping added and free sugar intake as low as possible", "https://www.efsa.europa.eu/en/news/added-and-free-sugars-should-be-low-possible"),
            ),
        ),
        CuratedIngredientProfile(
            canonicalName = "Salt / Iodised Salt",
            chemicalName = "Sodium chloride (NaCl) + Potassium iodate/iodide",
            aliases = listOf("iodised salt", "iodized salt", "salt", "common salt", "sea salt", "rock salt", "black salt", "sodium"),
            tier = SafetyTier.ORANGE,
            whyGoodOrBad = "Essential electrolyte and iodine source in tiny amounts, but packaged snacks easily push sodium into dangerous excess.",
            bodyBenefits = "Maintains fluid balance, nerve impulse transmission, and thyroid function (via iodine).",
            harmsAndRisks = "Excess sodium raises blood pressure, stiffens blood vessels, and increases heart disease, stroke, and kidney strain.",
            findings = listOf(
                Sources.who(RegulatoryCategory.RECOMMENDATION, "WHO Sodium Reduction", "Recommends less than 2,000 mg sodium (~5g salt, under 1 teaspoon) per day for adults", "WHO Salt Reduction Fact Sheet", "https://www.who.int/news-room/fact-sheets/detail/salt-reduction"),
                Sources.fda(RegulatoryCategory.RECOMMENDATION, "FDA recommends limiting sodium below 2,300 mg/day", "https://www.fda.gov/food/nutrition-education-resources-materials/sodium-your-diet"),
            ),
        ),
        CuratedIngredientProfile(
            canonicalName = "Palm Oil / Palmolein",
            chemicalName = "Refined Elaeis guineensis triglycerides (Palmitic & Oleic acids)",
            aliases = listOf("palmolein", "palm oil", "edible vegetable oil", "refined palm", "palm kernel"),
            tier = SafetyTier.ORANGE,
            whyGoodOrBad = "Energy-dense cooking fat high in saturated palmitic acid; small amounts are tolerable, but regular fried intake harms heart health.",
            bodyBenefits = "Provides concentrated calories and natural tocotrienols (vitamin E family) when minimally refined.",
            harmsAndRisks = "High saturated fat (~50%) elevates LDL cholesterol; high-temperature refining creates 3-MCPD and glycidyl ester contaminants.",
            findings = listOf(
                Sources.efsa(RegulatoryCategory.RESTRICTION, "Strict EU limits on glycidyl fatty acid esters & 3-MCPD processing contaminants in refined palm oils", "https://www.efsa.europa.eu/en/news/process-contaminants-vegetable-oils-and-foods"),
                Sources.who(RegulatoryCategory.RECOMMENDATION, "WHO Saturated Fat Guideline", "Recommends keeping saturated fats below 10% of daily calories and preferring unsaturated oils", "WHO Healthy Diet", "https://www.who.int/news-room/fact-sheets/detail/healthy-diet"),
            ),
        ),
        CuratedIngredientProfile(
            canonicalName = "Refined Vegetable Oil (Sunflower / Corn / Soy)",
            chemicalName = "Refined polyunsaturated triglycerides (Linoleic acid rich)",
            aliases = listOf("sunflower oil", "soybean oil", "corn oil", "rice bran oil", "cottonseed oil", "vegetable oil", "canola oil"),
            tier = SafetyTier.ORANGE,
            whyGoodOrBad = "Provides essential fatty acids and vitamin E, but excessive refined omega-6 oils (especially reused for frying) oxidize easily.",
            bodyBenefits = "Supplies linoleic acid (essential omega-6) and fat-soluble Vitamin E for cell membranes.",
            harmsAndRisks = "Overconsumption skews omega-6:omega-3 balance toward inflammation; deep-frying produces lipid peroxides and aldehydes.",
            findings = listOf(
                Sources.who(RegulatoryCategory.RECOMMENDATION, "WHO Healthy Diet", "Keep total dietary fat below 30% of daily energy and avoid repeatedly heated fried oils", "WHO Healthy Diet", "https://www.who.int/news-room/fact-sheets/detail/healthy-diet"),
            ),
        ),
        CuratedIngredientProfile(
            canonicalName = "Refined Wheat Flour (Maida)",
            chemicalName = "Endosperm wheat starch & gluten protein",
            aliases = listOf("maida", "refined wheat flour", "enriched flour", "all purpose flour", "wheat flour"),
            tier = SafetyTier.ORANGE,
            whyGoodOrBad = "Quickly digestible carbohydrate source, but stripped of bran fiber, B-vitamins, and minerals.",
            bodyBenefits = "Provides fast carbohydrate energy and protein (gluten) when paired with fiber-rich meals.",
            harmsAndRisks = "High glycemic index spikes blood glucose and insulin; overconsumption contributes to weight gain and constipation.",
            findings = listOf(
                Sources.who(RegulatoryCategory.RECOMMENDATION, "WHO Carbohydrate Guidance", "Recommends prioritizing whole grains over refined starches to maintain at least 25g daily fiber", "WHO Healthy Diet", "https://www.who.int/news-room/fact-sheets/detail/healthy-diet"),
            ),
        ),
        CuratedIngredientProfile(
            canonicalName = "Maltodextrin",
            chemicalName = "Hydrolyzed D-glucose polysaccharide",
            aliases = listOf("maltodextrin", "corn starch", "modified starch", "tapioca starch", "potato starch"),
            tier = SafetyTier.ORANGE,
            whyGoodOrBad = "Used as a thickener and flavor carrier; safe in trace amounts but spikes blood sugar faster than table sugar.",
            bodyBenefits = "Quickly absorbed carbohydrate useful only for intense athletic endurance fueling.",
            harmsAndRisks = "Very high glycemic index (85–105); frequent intake stresses blood sugar regulation and may reduce gut mucus protection.",
            findings = listOf(
                Sources.fda(RegulatoryCategory.RECOMMENDATION, "Moderate intake if managing blood glucose or insulin resistance due to high glycemic response", "https://www.fda.gov/food/nutrition-facts-label/added-sugars-nutrition-facts-label"),
            ),
        ),
        CuratedIngredientProfile(
            canonicalName = "Citric Acid",
            chemicalName = "2-Hydroxypropane-1,2,3-tricarboxylic acid • E330 / INS 330",
            aliases = listOf("citric acid", "e330", "ins 330", "330", "malic acid", "e296", "ins 296", "296", "acetic acid", "e260"),
            tier = SafetyTier.ORANGE,
            whyGoodOrBad = "Common acidity regulator safe in small amounts, though manufactured industrial citric acid and excess acid erode tooth enamel.",
            bodyBenefits = "Natural citrate participates in the body's Krebs energy cycle and enhances mineral absorption.",
            harmsAndRisks = "Frequent acidic snacks erode tooth enamel and can aggravate acid reflux; industrial version is fermented via Aspergillus niger.",
        ),
        CuratedIngredientProfile(
            canonicalName = "Silicon Dioxide (Anticaking Agent)",
            chemicalName = "Amorphous silica (SiO₂) • E551 / INS 551",
            aliases = listOf("silicon dioxide", "anticaking", "e551", "ins 551", "551"),
            tier = SafetyTier.ORANGE,
            whyGoodOrBad = "Inert mineral flow agent used in tiny quantities to stop spice powders from clumping; avoid high cumulative intake.",
            bodyBenefits = null,
            harmsAndRisks = "Generally passes through unabsorbed, though EFSA is re-evaluating potential nanoparticle fraction effects on gut immunity.",
            findings = listOf(
                Sources.efsa(RegulatoryCategory.RESTRICTION, "Permitted only under specific food-grade particle specifications; under ongoing EFSA nano-fraction review", "https://www.efsa.europa.eu/en/efsajournal/pub/5088"),
            ),
        ),
        CuratedIngredientProfile(
            canonicalName = "Soy Lecithin (Emulsifier)",
            chemicalName = "Phosphatidylcholine / Phospholipids • E322 / INS 322",
            aliases = listOf("lecithin", "e322", "ins 322", "322"),
            tier = SafetyTier.ORANGE,
            whyGoodOrBad = "Common phospholipid emulsifier; harmless in small amounts, though soy-derived allergens and ultra-processed use warrant moderation.",
            bodyBenefits = "Contains choline phospholipids that support cell membrane structure and liver fat transport.",
            harmsAndRisks = "Potential soy allergen; high emulsifier diets are being studied for subtle gut microbiome effects.",
        ),
        CuratedIngredientProfile(
            canonicalName = "Milk Solids / Cheese Powder / Whey",
            chemicalName = "Lactose, casein & whey dairy proteins",
            aliases = listOf("milk solids", "cheese powder", "whey powder", "skimmed milk powder", "butter", "cream"),
            tier = SafetyTier.ORANGE,
            whyGoodOrBad = "Provides calcium and dairy protein, but processed snack powders carry saturated fat, sodium, and lactose.",
            bodyBenefits = "Supplies bioavailable calcium, vitamin B12, and complete amino acids for bone and muscle maintenance.",
            harmsAndRisks = "Excess dairy fat raises saturated fat intake; triggers bloating or discomfort in lactose-intolerant individuals.",
        ),
        CuratedIngredientProfile(
            canonicalName = "Baking Soda / Raising Agents",
            chemicalName = "Sodium bicarbonate (NaHCO₃) / Ammonium bicarbonate • E500 / E503",
            aliases = listOf("baking soda", "sodium bicarbonate", "raising agent", "e500", "ins 500", "500", "e503", "ins 503", "503", "e450", "450"),
            tier = SafetyTier.ORANGE,
            whyGoodOrBad = "Standard leavening salts safe in moderation, though phosphate/sodium raising agents add hidden sodium and phosphorus load.",
            bodyBenefits = null,
            harmsAndRisks = "Adds extra sodium; phosphate-based raising agents (E450) in excess can strain kidneys and vascular calcium balance.",
        ),
        CuratedIngredientProfile(
            canonicalName = "Yeast Extract / Hydrolyzed Protein",
            chemicalName = "Autolyzed yeast peptides & natural free glutamates",
            aliases = listOf("yeast extract", "hydrolyzed vegetable protein", "hvp"),
            tier = SafetyTier.ORANGE,
            whyGoodOrBad = "Savory flavoring rich in B-vitamins, yet contains concentrated free glutamates and sodium that encourage overeating.",
            bodyBenefits = "Provides trace B-complex vitamins and savory amino acids.",
            harmsAndRisks = "High free-glutamate and purine content; may trigger MSG-like sensitivity headaches or excess sodium intake.",
        ),
        CuratedIngredientProfile(
            canonicalName = "Honey / Jaggery (Unrefined Sweetener)",
            chemicalName = "Natural invert sugars, trace minerals & phenolic antioxidants",
            aliases = listOf("honey", "jaggery", "gur", "palm jaggery", "maple syrup", "coconut sugar"),
            tier = SafetyTier.ORANGE,
            whyGoodOrBad = "Unrefined natural sweetener with trace antioxidants and minerals, but still concentrated sugar—eat in moderation.",
            bodyBenefits = "Provides trace minerals (iron/potassium in jaggery) and soothing throat/antioxidant compounds (raw honey).",
            harmsAndRisks = "Raises blood glucose similarly to sugar if eaten in large quantities; not for infants under 1 year (honey).",
            findings = listOf(
                Sources.who(RegulatoryCategory.RECOMMENDATION, "WHO Free Sugars Guideline", "Count honey and syrups toward the recommended < 10% (ideally < 5%) daily free sugar limit", "WHO Sugars Guideline", "https://www.who.int/publications/i/item/9789241549028"),
                Sources.fda(RegulatoryCategory.RECOMMENDATION, "Do not give honey to infants under 12 months due to infant botulism risk", "https://www.fda.gov/food"),
            ),
        ),

        // ==================== YELLOW: GOOD TO EAT, BUT AS EARLY AS POSSIBLE ====================
        CuratedIngredientProfile(
            canonicalName = "Cold-Pressed / Virgin Oil (Olive / Mustard / Coconut / Sesame)",
            chemicalName = "Unrefined plant polyphenols & unsaturated fatty acids",
            aliases = listOf("olive oil", "extra virgin", "cold pressed", "mustard oil", "sesame oil", "flaxseed oil", "coconut oil", "groundnut oil"),
            tier = SafetyTier.YELLOW,
            whyGoodOrBad = "Nutritious unrefined oil rich in antioxidants, but oxidizes and turns rancid over time—eat as fresh and early as possible.",
            bodyBenefits = "Rich in heart-healthy monounsaturated fats, polyphenols, and fat-soluble antioxidants that reduce inflammation.",
            harmsAndRisks = "If stored too long or eaten late past peak freshness, light/oxygen turns unsaturated fats into rancid lipid peroxides.",
            findings = listOf(
                Sources.who(RegulatoryCategory.RECOMMENDATION, "WHO Healthy Diet", "Enjoy unsaturated plant oils in moderate portions and store away from heat/light so fats stay fresh", "WHO Healthy Diet", "https://www.who.int/news-room/fact-sheets/detail/healthy-diet"),
            ),
        ),
        CuratedIngredientProfile(
            canonicalName = "Nuts & Tree Nuts (Almonds / Peanuts / Walnuts / Cashews / Flax / Chia)",
            chemicalName = "Natural plant proteins, unsaturated fatty acids & vitamin E (tocopherols)",
            aliases = listOf(
                "tree nut", "tree nuts", "mixed nuts", "nuts",
                "almond", "almonds", "peanut", "peanuts", "walnut", "walnuts",
                "cashew", "cashews", "pistachio", "pistachios", "hazelnut", "hazelnuts",
                "pecan", "pecans", "macadamia", "brazil nut", "pine nut", "pine nuts",
                "flaxseed", "chia", "sesame seed", "sunflower seed", "pumpkin seed",
            ),
            tier = SafetyTier.YELLOW,
            whyGoodOrBad = "Nutrient-dense natural whole food packed with healthy fats, protein, and minerals. Eat early while fresh—natural unsaturated oils oxidize if stored too long.",
            bodyBenefits = "Supports heart, brain, and metabolic health via monounsaturated/omega-3 fats, vitamin E, magnesium, selenium, and plant protein.",
            harmsAndRisks = "Stale or poorly stored nuts turn rancid and can develop moisture-related mold (aflatoxins) if eaten late; avoid only if you have a tree-nut or peanut allergy.",
            findings = listOf(
                Sources.fda(RegulatoryCategory.RECOMMENDATION, "Major food allergen declaration required; healthy daily handful (~28–30g) recommended for non-allergic individuals", "https://www.fda.gov/food/food-labeling-nutrition/food-allergies"),
            ),
        ),
        CuratedIngredientProfile(
            canonicalName = "Whole Wheat Flour (Atta) / Wheat Germ / Bran",
            chemicalName = "Whole-grain wheat carbohydrates, germ lipids & insoluble fiber",
            aliases = listOf("whole wheat", "atta", "wheat germ", "wheat bran", "whole grain"),
            tier = SafetyTier.YELLOW,
            whyGoodOrBad = "Whole grain full of fiber and B-vitamins, but natural wheat-germ oils oxidize over months—eat fresh/early rather than stale.",
            bodyBenefits = "Improves gut motility, steadies blood sugar absorption, and supplies iron, magnesium, and B-vitamins.",
            harmsAndRisks = "Unlike bleached white flour, natural germ oils degrade if stored too long in heat/humidity; best consumed early.",
        ),
        CuratedIngredientProfile(
            canonicalName = "Fresh Fruit / Vegetable Pulp or Puree",
            chemicalName = "Natural phytonutrients, ascorbic acid & fruit enzymes",
            aliases = listOf("mango pulp", "tomato puree", "tomato paste", "apple juice", "fruit juice", "lemon juice", "orange juice"),
            tier = SafetyTier.YELLOW,
            whyGoodOrBad = "Rich in natural vitamins and enzymes when fresh, but degrades and ferments quickly once opened or stored late.",
            bodyBenefits = "Delivers vitamin C, potassium, and plant carotenoids/polyphenols that support immunity and cellular repair.",
            harmsAndRisks = "Vitamin C degrades rapidly with time/heat, and unpreserved purees spoil quickly if eaten late.",
        ),
        CuratedIngredientProfile(
            canonicalName = "Probiotic / Fermented Dairy (Curd / Yogurt / Cultures)",
            chemicalName = "Live Lactobacillus / Bifidobacterium cultures",
            aliases = listOf("yogurt", "curd", "probiotic", "lactobacillus", "bifidobacterium", "kefir", "buttermilk"),
            tier = SafetyTier.YELLOW,
            whyGoodOrBad = "Live beneficial bacteria thrive early in shelf life and gradually die off or over-acidify if consumed late.",
            bodyBenefits = "Strengthens gut microbiome diversity, aids lactose digestion, and supports mucosal immunity.",
            harmsAndRisks = "Perishable live product; late consumption reduces live probiotic count and increases spoilage risk.",
        ),

        // ==================== GREEN: GOOD TO EAT ====================
        CuratedIngredientProfile(
            canonicalName = "Potato",
            chemicalName = "Solanum tuberosum tuber starch, potassium & vitamin C",
            aliases = listOf("potato", "potatoes", "aloo"),
            tier = SafetyTier.GREEN,
            whyGoodOrBad = "Whole natural vegetable rich in potassium, vitamin C, and resistant starch (when not heavily deep-fried).",
            bodyBenefits = "Provides clean energy, heart-supporting potassium, vitamin B6, and gut-friendly resistant starch.",
            harmsAndRisks = null,
        ),
        CuratedIngredientProfile(
            canonicalName = "Whole Millets / Oats / Brown Rice / Quinoa / Corn",
            chemicalName = "Complex whole-grain polysaccharides & dietary fiber",
            aliases = listOf("oats", "millet", "ragi", "jowar", "bajra", "quinoa", "brown rice", "rice", "corn", "maize"),
            tier = SafetyTier.GREEN,
            whyGoodOrBad = "Wholesome natural grain supplying steady energy, minerals, and dietary fiber.",
            bodyBenefits = "Supports sustained blood glucose release, healthy digestion, and heart health via soluble and insoluble fibers.",
            harmsAndRisks = null,
        ),
        CuratedIngredientProfile(
            canonicalName = "Lentils / Chickpea Flour (Besan) / Pulses",
            chemicalName = "Legume plant proteins, folate & prebiotic fiber",
            aliases = listOf("besan", "chickpea", "gram flour", "lentil", "dal", "moong", "urad", "chana", "soybean", "pea protein"),
            tier = SafetyTier.GREEN,
            whyGoodOrBad = "Nutrient-dense plant protein and prebiotic fiber source that supports muscle and gut health.",
            bodyBenefits = "Supplies essential amino acids, iron, folate, and slow-digesting carbs that stabilize blood sugar.",
            harmsAndRisks = null,
        ),
        CuratedIngredientProfile(
            canonicalName = "Turmeric",
            chemicalName = "Curcuma longa (Curcuminoids)",
            aliases = listOf("turmeric", "haldi", "curcumin"),
            tier = SafetyTier.GREEN,
            whyGoodOrBad = "Potent natural culinary spice with anti-inflammatory and antioxidant properties.",
            bodyBenefits = "Curcuminoids help modulate inflammatory pathways, combat oxidative stress, and support joint and digestive wellness.",
            harmsAndRisks = null,
        ),
        CuratedIngredientProfile(
            canonicalName = "Garlic & Onion",
            chemicalName = "Allium organosulfur compounds (Allicin / Quercetin)",
            aliases = listOf("garlic", "onion", "dehydrated onion", "dehydrated garlic"),
            tier = SafetyTier.GREEN,
            whyGoodOrBad = "Natural Allium vegetables packed with prebiotic fibers and cardioprotective sulfur compounds.",
            bodyBenefits = "Quercetin and allicin support immune defenses, healthy blood pressure, and beneficial gut bacteria.",
            harmsAndRisks = null,
        ),
        CuratedIngredientProfile(
            canonicalName = "Ginger",
            chemicalName = "Zingiber officinale (Gingerols & Shogaols)",
            aliases = listOf("ginger", "adrak"),
            tier = SafetyTier.GREEN,
            whyGoodOrBad = "Beneficial natural root spice known to soothe digestion and reduce nausea.",
            bodyBenefits = "Gingerols stimulate healthy gastric motility, ease bloating/nausea, and offer anti-inflammatory support.",
            harmsAndRisks = null,
        ),
        CuratedIngredientProfile(
            canonicalName = "Natural Spices & Herbs (Chilli, Pepper, Cumin, Coriander, Oregano)",
            chemicalName = "Natural phytochemicals (Capsaicin, Piperine, Cuminaldehyde)",
            aliases = listOf("chilli", "chili", "paprika", "black pepper", "pepper", "cumin", "coriander", "cardamom", "cinnamon", "clove", "fenugreek", "mint", "curry leaves", "oregano", "basil", "rosemary", "parsley", "thyme", "spices"),
            tier = SafetyTier.GREEN,
            whyGoodOrBad = "Natural culinary herbs and spices rich in antioxidants, micronutrients, and digestive phytonutrients.",
            bodyBenefits = "Boosts antioxidant intake, aids digestive enzyme secretion, and adds flavor without synthetic additives.",
            harmsAndRisks = null,
        ),
        CuratedIngredientProfile(
            canonicalName = "Vitamin C (Ascorbic Acid)",
            chemicalName = "L-Ascorbic acid • E300 / INS 300",
            aliases = listOf("ascorbic acid", "vitamin c", "e300", "ins 300", "300"),
            tier = SafetyTier.GREEN,
            whyGoodOrBad = "Essential water-soluble vitamin used as a safe natural antioxidant.",
            bodyBenefits = "Supports immune cell function, collagen synthesis, skin healing, and plant iron absorption.",
            harmsAndRisks = null,
        ),
        CuratedIngredientProfile(
            canonicalName = "Vitamin E (Tocopherols)",
            chemicalName = "Mixed α/γ/δ-Tocopherols • E306 / INS 306",
            aliases = listOf("tocopherol", "vitamin e", "e306", "ins 306", "306", "e307"),
            tier = SafetyTier.GREEN,
            whyGoodOrBad = "Natural fat-soluble vitamin antioxidant that protects oils and cells from oxidation.",
            bodyBenefits = "Protects cell membranes from free-radical damage and supports immune and skin health.",
            harmsAndRisks = null,
        ),
        CuratedIngredientProfile(
            canonicalName = "Water",
            chemicalName = "Dihydrogen monoxide (H₂O)",
            aliases = listOf("water", "purified water", "aqua"),
            tier = SafetyTier.GREEN,
            whyGoodOrBad = "Essential hydration medium with zero calories or additives.",
            bodyBenefits = "Supports circulation, temperature regulation, nutrient transport, and kidney filtration.",
            harmsAndRisks = null,
        ),
        CuratedIngredientProfile(
            canonicalName = "Cocoa Solids",
            chemicalName = "Theobroma cacao flavanols & theobromine",
            aliases = listOf("cocoa", "cacao", "cocoa powder", "cocoa solids"),
            tier = SafetyTier.GREEN,
            whyGoodOrBad = "Pure cocoa is rich in cardiovascular-protective flavanols and magnesium.",
            bodyBenefits = "Cocoa flavanols support nitric oxide blood flow, antioxidant defense, and cognitive focus.",
            harmsAndRisks = null,
        ),
        CuratedIngredientProfile(
            canonicalName = "Tomato / Dried Vegetables / Spinach / Beetroot",
            chemicalName = "Natural vegetable lycopene, nitrates & folate",
            aliases = listOf("tomato", "spinach", "beetroot", "carrot", "peas", "garlic powder", "onion powder"),
            tier = SafetyTier.GREEN,
            whyGoodOrBad = "Dehydrated or whole vegetables supplying vitamins, minerals, and plant antioxidants.",
            bodyBenefits = "Delivers phytonutrients (lycopene, beta-carotene, dietary nitrates) and trace minerals.",
            harmsAndRisks = null,
        ),
        CuratedIngredientProfile(
            canonicalName = "Dried Fruits & Berries (Raisins / Dates / Cranberries / Figs)",
            chemicalName = "Natural fruit sugars, polyphenols & potassium",
            aliases = listOf("raisin", "raisins", "dates", "date", "fig", "figs", "cranberry", "cranberries", "blueberry", "blueberries", "strawberry", "strawberries", "apricot", "apricots", "prune", "prunes"),
            tier = SafetyTier.GREEN,
            whyGoodOrBad = "Whole dried fruits providing dietary fiber, iron, potassium, and protective polyphenols.",
            bodyBenefits = "Supplies antioxidants, gut-supporting prebiotic fiber, and natural potassium for energy and heart health.",
            harmsAndRisks = null,
        ),
        CuratedIngredientProfile(
            canonicalName = "Natural Plant Gums & Fibers (Pectin / Guar Gum / Xanthan Gum)",
            chemicalName = "Soluble plant/fermented polysaccharides • E412 / E415 / E440",
            aliases = listOf("pectin", "guar gum", "xanthan gum", "psyllium", "inulin", "chicory root", "e412", "ins 412", "e415", "ins 415", "e440", "ins 440"),
            tier = SafetyTier.GREEN,
            whyGoodOrBad = "Natural soluble fibers used as thickeners that act as gentle prebiotics in small food amounts.",
            bodyBenefits = "Slows sugar absorption, supports satiety, and feeds beneficial gut bacteria.",
            harmsAndRisks = null,
        ),
    )

    fun findMatch(name: String, additiveCode: String?): CuratedIngredientProfile? {
        val normalizedName = name.lowercase(Locale.ROOT).trim()
        val normalizedCode = additiveCode?.lowercase(Locale.ROOT)?.replace("-", " ")?.trim()

        if (!normalizedCode.isNullOrBlank()) {
            val bareDigits = normalizedCode.removePrefix("ins ").removePrefix("e ").trim()
            val byCode = profiles.firstOrNull { profile ->
                profile.aliases.any { alias ->
                    alias == normalizedCode || alias == bareDigits
                }
            }
            if (byCode != null) return byCode
        }

        val sortedMatches = profiles.flatMap { profile ->
            profile.aliases.map { alias -> profile to alias }
        }.sortedByDescending { it.second.length }

        return sortedMatches.firstOrNull { (_, alias) ->
            normalizedName == alias ||
                (alias.length >= 4 && normalizedName.contains(alias))
        }?.first
    }
}
