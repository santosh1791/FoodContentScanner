import Foundation

struct CuratedIngredientProfile {
    let canonicalName: String
    let chemicalName: String
    let aliases: [String]
    let tier: SafetyTier
    let whyGoodOrBad: String
    let bodyBenefits: String?
    let harmsAndRisks: String?
    let findings: [RegulatoryFinding]

    init(
        canonicalName: String,
        chemicalName: String,
        aliases: [String],
        tier: SafetyTier,
        whyGoodOrBad: String,
        bodyBenefits: String?,
        harmsAndRisks: String?,
        findings: [RegulatoryFinding] = []
    ) {
        self.canonicalName = canonicalName
        self.chemicalName = chemicalName
        self.aliases = aliases
        self.tier = tier
        self.whyGoodOrBad = whyGoodOrBad
        self.bodyBenefits = bodyBenefits
        self.harmsAndRisks = harmsAndRisks
        self.findings = findings
    }
}

enum IngredientKnowledgeBase {

    private enum Sources {
        static func efsa(_ cat: RegulatoryCategory, _ detail: String, _ url: String) -> RegulatoryFinding {
            RegulatoryFinding(category: cat, authority: "European Union (EFSA)", detail: detail, sourceTitle: "EFSA Official Assessment", sourceUrl: url)
        }
        static func fda(_ cat: RegulatoryCategory, _ detail: String, _ url: String) -> RegulatoryFinding {
            RegulatoryFinding(category: cat, authority: "United States (FDA)", detail: detail, sourceTitle: "US FDA Official Notice", sourceUrl: url)
        }
        static func fssai(_ cat: RegulatoryCategory, _ detail: String, _ url: String) -> RegulatoryFinding {
            RegulatoryFinding(category: cat, authority: "India (FSSAI)", detail: detail, sourceTitle: "FSSAI Official Regulation", sourceUrl: url)
        }
        static func ukFsa(_ cat: RegulatoryCategory, _ detail: String, _ url: String) -> RegulatoryFinding {
            RegulatoryFinding(category: cat, authority: "United Kingdom (FSA)", detail: detail, sourceTitle: "UK Food Standards Agency", sourceUrl: url)
        }
        static func canada(_ cat: RegulatoryCategory, _ detail: String, _ url: String) -> RegulatoryFinding {
            RegulatoryFinding(category: cat, authority: "Canada (Health Canada)", detail: detail, sourceTitle: "Health Canada Official Guidance", sourceUrl: url)
        }
        static func fsanz(_ cat: RegulatoryCategory, _ detail: String, _ url: String) -> RegulatoryFinding {
            RegulatoryFinding(category: cat, authority: "Australia & New Zealand (FSANZ)", detail: detail, sourceTitle: "FSANZ Food Standards", sourceUrl: url)
        }
        static func japan(_ cat: RegulatoryCategory, _ detail: String, _ url: String) -> RegulatoryFinding {
            RegulatoryFinding(category: cat, authority: "Japan (MHLW)", detail: detail, sourceTitle: "Japan MHLW Food Safety", sourceUrl: url)
        }
        static func california(_ cat: RegulatoryCategory, _ detail: String, _ url: String) -> RegulatoryFinding {
            RegulatoryFinding(category: cat, authority: "California (OEHHA / AB 418)", detail: detail, sourceTitle: "California Official Notice", sourceUrl: url)
        }
        static func who(_ cat: RegulatoryCategory, _ authority: String, _ detail: String, _ title: String, _ url: String) -> RegulatoryFinding {
            RegulatoryFinding(category: cat, authority: authority, detail: detail, sourceTitle: title, sourceUrl: url)
        }
    }

    private static let profiles: [CuratedIngredientProfile] = [
        // ==================== DEEP RED: DO NOT EAT AT ALL ====================
        CuratedIngredientProfile(
            canonicalName: "Potassium Bromate",
            chemicalName: "Potassium bromate (KBrO₃) • E924 / INS 924",
            aliases: ["potassium bromate", "e924", "ins 924", "924", "bromate"],
            tier: .deepRed,
            whyGoodOrBad: "Classified as a possible human carcinogen (IARC Group 2B) with documented DNA damage and kidney toxicity.",
            bodyBenefits: nil,
            harmsAndRisks: "Causes oxidative DNA damage, thyroid disruption, and kidney/nervous system toxicity in animal studies; residual bromate can survive baking.",
            findings: [
                Sources.fssai(.ban, "Banned as a flour/bread additive across India since 2016", "https://www.fssai.gov.in/upload/uploadfiles/files/Notification_Potassium_Bromate_21_06_2016.pdf"),
                Sources.efsa(.ban, "Prohibited in food across the European Union", "https://food.ec.europa.eu/safety/food-improvement-agents/additives_en"),
                Sources.ukFsa(.ban, "Banned as a flour treatment agent in the UK", "https://www.food.gov.uk/business-guidance/approved-additives-and-e-numbers"),
                Sources.canada(.ban, "Removed from Canada's permitted food additives list", "https://www.canada.ca/en/health-canada/services/food-nutrition/food-safety/food-additives/lists-permitted.html"),
                Sources.fsanz(.ban, "Not permitted as a food additive in Australia & New Zealand", "https://www.foodstandards.gov.au/consumer/additives"),
                Sources.california(.ban, "Banned in food under California Food Safety Act (AB 418)", "https://leginfo.legislature.ca.gov/faces/billNavClient.xhtml?bill_id=202320240AB418")
            ]
        ),
        CuratedIngredientProfile(
            canonicalName: "Titanium Dioxide",
            chemicalName: "Titanium(IV) dioxide (TiO₂) • E171 / INS 171",
            aliases: ["titanium dioxide", "e171", "ins 171", "171", "ci 77891"],
            tier: .deepRed,
            whyGoodOrBad: "No nutritional value; nanoparticles accumulate in tissues and cannot be cleared of genotoxicity concerns.",
            bodyBenefits: nil,
            harmsAndRisks: "EFSA concluded E171 can no longer be considered safe as a food additive due to potential DNA strand breakage and gut inflammation.",
            findings: [
                Sources.efsa(.ban, "Banned in all foods across the EU (Regulation 2022/63) after EFSA safety re-evaluation", "https://www.efsa.europa.eu/en/news/titanium-dioxide-e171-no-longer-considered-safe-when-used-food-additive"),
                RegulatoryFinding(category: .ban, authority: "Switzerland (FSVO)", detail: "Banned in foods in Switzerland following EU Regulation 2022/63", sourceTitle: "Swiss FSVO Food Safety", sourceUrl: "https://www.blv.admin.ch/blv/en/home/lebensmittel-und-ernaehrung/lebensmittelsicherheit/stoffe-im-fokus/zusatzstoffe.html"),
                RegulatoryFinding(category: .ban, authority: "Saudi Arabia (SFDA)", detail: "Prohibited Titanium Dioxide (E171) as a food additive", sourceTitle: "Saudi FDA Food Additives Notice", sourceUrl: "https://www.sfda.gov.sa/en"),
                Sources.fda(.recommendation, "Currently permitted in US with color-additive cap (max 1% by weight); consumer advocacy petitions under review", "https://www.fda.gov/industry/color-additive-inventories/summary-color-additives-use-united-states-foods-drugs-cosmetics-and-medical-devices")
            ]
        ),
        CuratedIngredientProfile(
            canonicalName: "Brominated Vegetable Oil (BVO)",
            chemicalName: "Brominated triglycerides • E443 / INS 443",
            aliases: ["brominated vegetable oil", "bvo", "e443", "ins 443", "443"],
            tier: .deepRed,
            whyGoodOrBad: "Bromine accumulates in fatty tissues and causes thyroid, neurological, and organ toxicity.",
            bodyBenefits: nil,
            harmsAndRisks: "Linked to thyroid hormone disruption, memory loss, nerve disorders, and heart/liver tissue lesions.",
            findings: [
                Sources.fda(.ban, "Revoked food authorization across the US (effective 2024)", "https://www.fda.gov/food/food-additives-petitions/brominated-vegetable-oil-bvo"),
                Sources.efsa(.ban, "Not authorized as a food additive in the European Union", "https://food.ec.europa.eu/safety/food-improvement-agents/additives_en"),
                Sources.ukFsa(.ban, "Prohibited in food and beverages in the UK", "https://www.food.gov.uk/business-guidance/approved-additives-and-e-numbers"),
                Sources.japan(.ban, "Banned as a food additive in Japan", "https://www.mhlw.go.jp/english/topics/foodsafety/foodadditives/index.html"),
                Sources.fssai(.ban, "Not permitted in beverages under FSSAI Food Additive Regulations", "https://www.fssai.gov.in/")
            ]
        ),
        CuratedIngredientProfile(
            canonicalName: "Azodicarbonamide (ADA)",
            chemicalName: "1,1'-Azobis(formamide) • E927a / INS 927a",
            aliases: ["azodicarbonamide", "e927a", "ins 927a", "927a"],
            tier: .deepRed,
            whyGoodOrBad: "Industrial foaming agent whose breakdown products (semicarbazide and urethane) are carcinogenic.",
            bodyBenefits: nil,
            harmsAndRisks: "Breaks down during baking into urethane (a recognized carcinogen) and semicarbazide; can trigger respiratory sensitization and asthma.",
            findings: [
                Sources.efsa(.ban, "Banned as a flour treatment agent in the European Union", "https://food.ec.europa.eu/safety/food-improvement-agents/additives_en"),
                Sources.ukFsa(.ban, "Prohibited in food in the United Kingdom", "https://www.food.gov.uk/business-guidance/approved-additives-and-e-numbers"),
                Sources.fsanz(.ban, "Not permitted in food in Australia & New Zealand", "https://www.foodstandards.gov.au/consumer/additives"),
                RegulatoryFinding(category: .ban, authority: "Singapore (SFA)", detail: "Prohibited as a food additive in Singapore", sourceTitle: "Singapore Food Agency", sourceUrl: "https://www.sfa.gov.sg/food-information/food-additives/food-additives-in-singapore"),
                Sources.fda(.restriction, "Permitted in US bread dough strictly up to 45 ppm", "https://www.accessdata.fda.gov/scripts/cdrh/cfdocs/cfcfr/CFRSearch.cfm?fr=172.806")
            ]
        ),
        CuratedIngredientProfile(
            canonicalName: "Erythrosine (Red No. 3)",
            chemicalName: "2,4,5,7-Tetraiodofluorescein disodium • E127 / INS 127",
            aliases: ["erythrosine", "red 3", "red no. 3", "fd&c red no. 3", "e127", "ins 127", "127"],
            tier: .deepRed,
            whyGoodOrBad: "Synthetic iodine-containing dye linked to thyroid tumors in animal studies and behavioral issues in children.",
            bodyBenefits: nil,
            harmsAndRisks: "Disrupts thyroid hormone signaling and induced thyroid carcinogenesis in high-dose animal bioassays.",
            findings: [
                Sources.fda(.ban, "Revoked authorization in food & ingested drugs (US FDA 2025 order)", "https://www.fda.gov/food/hfp-constituent-updates/fda-revoke-authorization-use-red-no-3-food-and-ingested-drugs"),
                Sources.california(.ban, "Banned in food under California Food Safety Act (AB 418)", "https://leginfo.legislature.ca.gov/faces/billNavClient.xhtml?bill_id=202320240AB418"),
                Sources.efsa(.restriction, "Strictly restricted in the EU (permitted only in cocktail/candied cherries)", "https://www.efsa.europa.eu/en/efsajournal/pub/1854")
            ]
        ),
        CuratedIngredientProfile(
            canonicalName: "Partially Hydrogenated Oil (Trans Fat)",
            chemicalName: "Industrial trans-fatty acids (elaidic acid)",
            aliases: ["partially hydrogenated", "trans fat", "hydrogenated vegetable oil", "hydrogenated palm", "vanaspati"],
            tier: .deepRed,
            whyGoodOrBad: "Industrial trans fats have zero safe intake level and sharply raise heart attack and stroke risk.",
            bodyBenefits: nil,
            harmsAndRisks: "Simultaneously raises LDL (bad) cholesterol, lowers HDL (good) cholesterol, promotes systemic inflammation, and drives coronary artery disease.",
            findings: [
                Sources.fda(.ban, "Revoked GRAS status for Partially Hydrogenated Oils across the US", "https://www.fda.gov/food/food-additives-petitions/trans-fat"),
                Sources.canada(.ban, "Banned partially hydrogenated oils in all foods sold in Canada", "https://www.canada.ca/en/health-canada/services/food-nutrition/healthy-eating/trans-fat.html"),
                Sources.efsa(.restriction, "Legal cap of max 2g industrial trans fat per 100g fat across the EU", "https://food.ec.europa.eu/safety/labelling-and-nutrition/trans-fat-food_en"),
                Sources.fssai(.restriction, "Strict 2% industrial trans fat legal cap enforced by FSSAI in India", "https://www.fssai.gov.in/"),
                Sources.who(.recommendation, "WHO (REPLACE Initiative)", "Recommends eliminating industrial trans fats and keeping total trans fat below 1% of daily energy", "WHO Trans Fat Elimination", "https://www.who.int/teams/nutrition-and-food-safety/replace-trans-fat")
            ]
        ),
        CuratedIngredientProfile(
            canonicalName: "Propylparaben",
            chemicalName: "Propyl 4-hydroxybenzoate • E216 / INS 216",
            aliases: ["propylparaben", "e216", "ins 216", "216"],
            tier: .deepRed,
            whyGoodOrBad: "Endocrine-disrupting synthetic preservative banned from food in major jurisdictions.",
            bodyBenefits: nil,
            harmsAndRisks: "Mimics estrogen, disrupts reproductive hormone signaling, and reduces sperm count in animal studies.",
            findings: [
                Sources.efsa(.ban, "Removed from EU approved food additive list (E216 banned)", "https://www.efsa.europa.eu/en/efsajournal/pub/83"),
                Sources.california(.ban, "Banned in food under California Food Safety Act (AB 418)", "https://leginfo.legislature.ca.gov/faces/billNavClient.xhtml?bill_id=202320240AB418"),
                Sources.ukFsa(.ban, "Not approved as a food preservative in the UK", "https://www.food.gov.uk/business-guidance/approved-additives-and-e-numbers")
            ]
        ),

        // ==================== RED: BAD TO EAT ====================
        CuratedIngredientProfile(
            canonicalName: "Monosodium Glutamate (MSG)",
            chemicalName: "Sodium (2S)-2-amino-5-hydroxy-5-oxopentanoate • E621 / INS 621",
            aliases: ["monosodium glutamate", "msg", "e621", "ins 621", "621"],
            tier: .red,
            whyGoodOrBad: "Ultra-processed flavor enhancer engineered to trigger hyper-palatability and overeating.",
            bodyBenefits: nil,
            harmsAndRisks: "Drives excessive sodium & calorie intake; can trigger headaches, flushing, palpitations, or nausea in sensitive individuals.",
            findings: [
                Sources.efsa(.restriction, "Not allowed in infant/baby foods; group Acceptable Daily Intake capped at 30 mg/kg bw/day in EU", "https://www.efsa.europa.eu/en/efsajournal/pub/4910"),
                Sources.fssai(.restriction, "Prohibited in infant foods and subject to mandatory labeling rules in India", "https://www.fssai.gov.in/"),
                Sources.fda(.recommendation, "Recognized as GRAS in US, but recommends clear ingredient labeling and mindful intake for sensitive consumers", "https://www.fda.gov/food/food-additives-petitions/questions-and-answers-monosodium-glutamate-msg")
            ]
        ),
        CuratedIngredientProfile(
            canonicalName: "Disodium Guanylate",
            chemicalName: "Disodium 5'-guanylate • E627 / INS 627",
            aliases: ["disodium guanylate", "e627", "ins 627", "627"],
            tier: .red,
            whyGoodOrBad: "Synthetic nucleotide flavor enhancer typically paired with glutamates to intensify savory snack cravings.",
            bodyBenefits: nil,
            harmsAndRisks: "Purine-derived additive unsuitable for people with gout or elevated uric acid; banned in infant foods and promotes overconsumption.",
            findings: [
                Sources.efsa(.restriction, "Prohibited in foods for infants and young children across the EU", "https://food.ec.europa.eu/safety/food-improvement-agents/additives_en"),
                Sources.fsanz(.restriction, "Not permitted in infant foods in Australia & New Zealand", "https://www.foodstandards.gov.au/consumer/additives"),
                Sources.efsa(.recommendation, "Avoid or minimize if managing gout, kidney stones, or high uric acid due to purine metabolism", "https://food.ec.europa.eu/safety/food-improvement-agents/additives_en")
            ]
        ),
        CuratedIngredientProfile(
            canonicalName: "Disodium Inosinate",
            chemicalName: "Disodium 5'-inosinate • E631 / INS 631",
            aliases: ["disodium inosinate", "e631", "ins 631", "631"],
            tier: .red,
            whyGoodOrBad: "Synthetic umami enhancer commonly used in chips and instant noodles to mask low-quality ingredients.",
            bodyBenefits: nil,
            harmsAndRisks: "Metabolizes into purines (avoid in gout/hyperuricemia); drives hyper-palatable snacking and often derived from animal or bacterial fermentation.",
            findings: [
                Sources.efsa(.restriction, "Prohibited in foods for infants and young children across the EU", "https://food.ec.europa.eu/safety/food-improvement-agents/additives_en"),
                Sources.fsanz(.restriction, "Not permitted in infant foods in Australia & New Zealand", "https://www.foodstandards.gov.au/consumer/additives"),
                Sources.efsa(.recommendation, "Limit intake if sensitive to glutamates/purines or reducing ultra-processed snacks", "https://food.ec.europa.eu/safety/food-improvement-agents/additives_en")
            ]
        ),
        CuratedIngredientProfile(
            canonicalName: "TBHQ (Tertiary Butylhydroquinone)",
            chemicalName: "2-(1,1-Dimethylethyl)-1,4-benzenediol • E319 / INS 319",
            aliases: ["tbhq", "tertiary butylhydroquinone", "e319", "ins 319", "319"],
            tier: .red,
            whyGoodOrBad: "Petroleum-derived synthetic antioxidant used to extend shelf life of fried snacks and oils.",
            bodyBenefits: nil,
            harmsAndRisks: "Linked in studies to immune cell disruption, DNA/cellular stress at high exposures, and vision/neurological irritation.",
            findings: [
                Sources.japan(.ban, "Not approved as a food additive in Japan", "https://www.mhlw.go.jp/english/topics/foodsafety/foodadditives/index.html"),
                Sources.efsa(.restriction, "Strict 200 mg/kg oil cap and excluded from infant foods in EU (ADI 0.7 mg/kg bw)", "https://www.efsa.europa.eu/en/efsajournal/pub/84"),
                Sources.fda(.restriction, "Legally capped at max 0.02% of oil/fat content under US 21 CFR 172.185", "https://www.accessdata.fda.gov/scripts/cdrh/cfdocs/cfcfr/CFRSearch.cfm?fr=172.185"),
                Sources.efsa(.recommendation, "Minimize frequent fried snack intake to stay well below the daily 0.7 mg/kg limit", "https://www.efsa.europa.eu/en/efsajournal/pub/84")
            ]
        ),
        CuratedIngredientProfile(
            canonicalName: "BHA (Butylated Hydroxyanisole)",
            chemicalName: "2/3-tert-Butyl-4-hydroxyanisole • E320 / INS 320",
            aliases: ["bha", "butylated hydroxyanisole", "e320", "ins 320", "320"],
            tier: .red,
            whyGoodOrBad: "Synthetic preservative classified as 'reasonably anticipated to be a human carcinogen' by the US National Toxicology Program.",
            bodyBenefits: nil,
            harmsAndRisks: "Endocrine disruption and forestomach tumors in rodent studies; California Prop 65 listed carcinogen.",
            findings: [
                Sources.california(.restriction, "Listed under California Proposition 65 requiring cancer warning above safe harbor limit", "https://oehha.ca.gov/proposition-65/chemicals/butylated-hydroxyanisole-bha"),
                Sources.efsa(.restriction, "Prohibited in infant foods and tightly restricted by food category in EU", "https://www.efsa.europa.eu/en/efsajournal/pub/2392"),
                Sources.japan(.restriction, "Restricted strictly to palm/palm kernel oils and butter in Japan", "https://www.mhlw.go.jp/english/topics/foodsafety/foodadditives/index.html")
            ]
        ),
        CuratedIngredientProfile(
            canonicalName: "BHT (Butylated Hydroxytoluene)",
            chemicalName: "2,6-Di-tert-butyl-4-methylphenol • E321 / INS 321",
            aliases: ["bht", "butylated hydroxytoluene", "e321", "ins 321", "321"],
            tier: .red,
            whyGoodOrBad: "Synthetic antioxidant derived from toluene; potential endocrine and liver stressor.",
            bodyBenefits: nil,
            harmsAndRisks: "High doses caused liver, thyroid, and kidney stress in animal bioassays; linked to hyperactivity in sensitive children.",
            findings: [
                Sources.efsa(.restriction, "Excluded from infant foods and capped with strict ADI (0.25 mg/kg bw) in EU", "https://www.efsa.europa.eu/en/efsajournal/pub/2588"),
                Sources.japan(.restriction, "Strictly limited to specific fats and fish oils in Japan", "https://www.mhlw.go.jp/english/topics/foodsafety/foodadditives/index.html")
            ]
        ),
        CuratedIngredientProfile(
            canonicalName: "Tartrazine (Yellow 5)",
            chemicalName: "Trisodium azo dye • E102 / INS 102",
            aliases: ["tartrazine", "yellow 5", "fd&c yellow 5", "e102", "ins 102", "102"],
            tier: .red,
            whyGoodOrBad: "Synthetic azo dye linked to childhood hyperactivity, allergic urticaria, and asthma flare-ups.",
            bodyBenefits: nil,
            harmsAndRisks: "Coal-tar/petroleum azo dye associated with behavioral hyperactivity in children and aspirin-cross-reactive hives.",
            findings: [
                Sources.efsa(.restriction, "Mandatory EU warning label: 'May have an adverse effect on activity and attention in children'", "https://www.efsa.europa.eu/en/efsajournal/pub/1331"),
                Sources.ukFsa(.restriction, "Mandatory Southampton-Six hyperactivity warning label in the UK", "https://www.food.gov.uk/business-guidance/food-colours-and-hyperactivity"),
                Sources.ukFsa(.recommendation, "UK FSA advises avoiding Tartrazine for children showing signs of hyperactivity/ADHD", "https://www.food.gov.uk/business-guidance/food-colours-and-hyperactivity")
            ]
        ),
        CuratedIngredientProfile(
            canonicalName: "Sunset Yellow FCF (Yellow 6)",
            chemicalName: "Disodium azo naphthalenesulfonate • E110 / INS 110",
            aliases: ["sunset yellow", "yellow 6", "fd&c yellow 6", "e110", "ins 110", "110"],
            tier: .red,
            whyGoodOrBad: "Synthetic azo food coloring associated with behavioral effects and allergic sensitivity.",
            bodyBenefits: nil,
            harmsAndRisks: "Can trigger histamine-like allergy symptoms, stomach upset, and hyperactivity in children.",
            findings: [
                Sources.efsa(.restriction, "Mandatory EU hyperactivity warning label & lowered ADI (4 mg/kg bw)", "https://www.efsa.europa.eu/en/efsajournal/pub/3765"),
                Sources.ukFsa(.restriction, "Mandatory UK warning label on foods containing E110", "https://www.food.gov.uk/business-guidance/food-colours-and-hyperactivity")
            ]
        ),
        CuratedIngredientProfile(
            canonicalName: "Allura Red AC (Red 40)",
            chemicalName: "Disodium azo naphthalenesulfonate • E129 / INS 129",
            aliases: ["allura red", "red 40", "fd&c red 40", "e129", "ins 129", "129"],
            tier: .red,
            whyGoodOrBad: "Widely used petroleum-derived red dye linked to gut inflammation in animal studies and hyperactivity.",
            bodyBenefits: nil,
            harmsAndRisks: "May aggravate ADHD/hyperactivity symptoms in sensitive children and promote intestinal inflammation in experimental models.",
            findings: [
                Sources.efsa(.restriction, "Mandatory EU warning label: 'May have an adverse effect on activity and attention in children'", "https://www.efsa.europa.eu/en/efsajournal/pub/1327"),
                Sources.ukFsa(.restriction, "Mandatory UK hyperactivity warning label on products with E129", "https://www.food.gov.uk/business-guidance/food-colours-and-hyperactivity"),
                Sources.ukFsa(.recommendation, "Recommended to prefer naturally colored foods, especially for children", "https://www.food.gov.uk/business-guidance/food-colours-and-hyperactivity")
            ]
        ),
        CuratedIngredientProfile(
            canonicalName: "Caramel Colour IV (Ammonia-Sulfite)",
            chemicalName: "Sulfite ammonia caramel • E150d / INS 150d",
            aliases: ["caramel colour", "caramel color", "150d", "e150d", "ins 150d", "150c", "e150c"],
            tier: .red,
            whyGoodOrBad: "Chemically processed dark coloring that can contain 4-methylimidazole (4-MEI), a possible carcinogen.",
            bodyBenefits: nil,
            harmsAndRisks: "Byproduct 4-MEI caused lung tumors in rodent studies; strictly capped under California Proposition 65.",
            findings: [
                Sources.california(.restriction, "4-Methylimidazole (4-MEI) byproduct listed under California Prop 65 threshold", "https://oehha.ca.gov/proposition-65/chemicals/4-methylimidazole"),
                Sources.efsa(.restriction, "EU legal purity limits set on 4-MEI in Class III & IV caramel colours", "https://www.efsa.europa.eu/en/efsajournal/pub/2004")
            ]
        ),
        CuratedIngredientProfile(
            canonicalName: "Sodium Benzoate",
            chemicalName: "Sodium benzoate (C₇H₅NaO₂) • E211 / INS 211",
            aliases: ["sodium benzoate", "e211", "ins 211", "211", "potassium benzoate", "e212"],
            tier: .red,
            whyGoodOrBad: "Synthetic preservative that can react with Vitamin C (ascorbic acid) to form benzene, a known carcinogen.",
            bodyBenefits: nil,
            harmsAndRisks: "Potential benzene formation in acidic drinks with Vitamin C; associated with hyperactivity in the UK Southampton study.",
            findings: [
                Sources.efsa(.restriction, "Prohibited in infant foods and capped under EU preservative limits", "https://www.efsa.europa.eu/en/efsajournal/pub/4433"),
                Sources.fda(.recommendation, "FDA advises avoiding co-formulation with ascorbic acid where benzene can form in drinks", "https://www.fda.gov/food/environmental-contaminants-food/questions-and-answers-occurrence-benzene-soft-drinks-and-other-beverages")
            ]
        ),
        CuratedIngredientProfile(
            canonicalName: "Aspartame",
            chemicalName: "N-(L-α-Aspartyl)-L-phenylalanine, 1-methyl ester • E951 / INS 951",
            aliases: ["aspartame", "e951", "ins 951", "951"],
            tier: .red,
            whyGoodOrBad: "Artificial sweetener classified by WHO/IARC (2023) as 'possibly carcinogenic to humans' (Group 2B).",
            bodyBenefits: nil,
            harmsAndRisks: "Dangerous for phenylketonuria (PKU); breaks down into methanol and phenylalanine; may disrupt glucose tolerance.",
            findings: [
                Sources.efsa(.restriction, "Mandatory PKU warning label ('contains a source of phenylalanine') & excluded from infant foods", "https://www.efsa.europa.eu/en/topics/topic/aspartame"),
                Sources.who(.recommendation, "WHO / IARC (Group 2B)", "Classified as possibly carcinogenic (2B); WHO advises keeping non-sugar sweetener use low", "WHO Aspartame Hazard Assessment", "https://www.who.int/news/item/14-07-2023-aspartame-hazard-and-risk-assessment-results-released")
            ]
        ),
        CuratedIngredientProfile(
            canonicalName: "High Fructose Corn Syrup (HFCS)",
            chemicalName: "Glucose-fructose syrup",
            aliases: ["high fructose corn syrup", "hfcs", "glucose-fructose", "liquid glucose", "invert sugar syrup"],
            tier: .red,
            whyGoodOrBad: "Concentrated industrial sugar driving fatty liver disease, insulin resistance, and visceral obesity.",
            bodyBenefits: nil,
            harmsAndRisks: "Free fructose is metabolized almost exclusively in the liver, raising triglycerides, uric acid, and non-alcoholic fatty liver risk.",
            findings: [
                Sources.efsa(.recommendation, "EFSA advises keeping added and free sugars as low as possible in the diet", "https://www.efsa.europa.eu/en/news/added-and-free-sugars-should-be-low-possible"),
                Sources.who(.recommendation, "WHO Free Sugars Guideline", "WHO recommends limiting free sugars to less than 10% (ideally < 5%) of total daily energy", "WHO Sugars Guideline", "https://www.who.int/publications/i/item/9789241549028")
            ]
        ),

        // ==================== ORANGE: GOOD TO EAT, BAD TO EAT MORE ====================
        CuratedIngredientProfile(
            canonicalName: "Sugar / Sucrose",
            chemicalName: "α-D-Glucopyranosyl-(1→2)-β-D-fructofuranoside",
            aliases: ["sugar", "cane sugar", "sucrose", "dextrose", "glucose", "fructose"],
            tier: .orange,
            whyGoodOrBad: "Provides quick energy in small amounts, but excess intake causes blood sugar spikes, weight gain, and diabetes.",
            bodyBenefits: "Rapidly supplies glucose fuel for brain and muscle activity during short bursts of exertion.",
            harmsAndRisks: "Frequent or high intake drives dental caries, insulin resistance, fatty liver, and chronic inflammation.",
            findings: [
                Sources.who(.recommendation, "WHO Free Sugars Guideline", "Recommends reducing free sugars below 10% (ideally < 5%, ~25g/day) of total energy intake", "WHO Sugars Guideline", "https://www.who.int/publications/i/item/9789241549028"),
                Sources.efsa(.recommendation, "Advises keeping added and free sugar intake as low as possible", "https://www.efsa.europa.eu/en/news/added-and-free-sugars-should-be-low-possible")
            ]
        ),
        CuratedIngredientProfile(
            canonicalName: "Salt / Iodised Salt",
            chemicalName: "Sodium chloride (NaCl) + Potassium iodate/iodide",
            aliases: ["iodised salt", "iodized salt", "salt", "common salt", "sea salt", "rock salt", "black salt", "sodium"],
            tier: .orange,
            whyGoodOrBad: "Essential electrolyte and iodine source in tiny amounts, but packaged snacks easily push sodium into dangerous excess.",
            bodyBenefits: "Maintains fluid balance, nerve impulse transmission, and thyroid function (via iodine).",
            harmsAndRisks: "Excess sodium raises blood pressure, stiffens blood vessels, and increases heart disease, stroke, and kidney strain.",
            findings: [
                Sources.who(.recommendation, "WHO Sodium Reduction", "Recommends less than 2,000 mg sodium (~5g salt) per day for adults", "WHO Salt Reduction Fact Sheet", "https://www.who.int/news-room/fact-sheets/detail/salt-reduction"),
                Sources.fda(.recommendation, "FDA recommends limiting sodium below 2,300 mg/day", "https://www.fda.gov/food/nutrition-education-resources-materials/sodium-your-diet")
            ]
        ),
        CuratedIngredientProfile(
            canonicalName: "Palm Oil / Palmolein",
            chemicalName: "Refined Elaeis guineensis triglycerides (Palmitic & Oleic acids)",
            aliases: ["palmolein", "palm oil", "edible vegetable oil", "refined palm", "palm kernel"],
            tier: .orange,
            whyGoodOrBad: "Energy-dense cooking fat high in saturated palmitic acid; small amounts are tolerable, but regular fried intake harms heart health.",
            bodyBenefits: "Provides concentrated calories and natural tocotrienols (vitamin E family) when minimally refined.",
            harmsAndRisks: "High saturated fat (~50%) elevates LDL cholesterol; high-temperature refining creates 3-MCPD and glycidyl ester contaminants.",
            findings: [
                Sources.efsa(.restriction, "Strict EU limits on glycidyl fatty acid esters & 3-MCPD processing contaminants in refined palm oils", "https://www.efsa.europa.eu/en/news/process-contaminants-vegetable-oils-and-foods"),
                Sources.who(.recommendation, "WHO Saturated Fat Guideline", "Recommends keeping saturated fats below 10% of daily calories and preferring unsaturated oils", "WHO Healthy Diet", "https://www.who.int/news-room/fact-sheets/detail/healthy-diet")
            ]
        ),
        CuratedIngredientProfile(
            canonicalName: "Refined Vegetable Oil (Sunflower / Corn / Soy)",
            chemicalName: "Refined polyunsaturated triglycerides (Linoleic acid rich)",
            aliases: ["sunflower oil", "soybean oil", "corn oil", "rice bran oil", "cottonseed oil", "vegetable oil", "canola oil"],
            tier: .orange,
            whyGoodOrBad: "Provides essential fatty acids and vitamin E, but excessive refined omega-6 oils (especially reused for frying) oxidize easily.",
            bodyBenefits: "Supplies linoleic acid (essential omega-6) and fat-soluble Vitamin E for cell membranes.",
            harmsAndRisks: "Overconsumption skews omega-6:omega-3 balance toward inflammation; deep-frying produces lipid peroxides and aldehydes.",
            findings: [
                Sources.who(.recommendation, "WHO Healthy Diet", "Keep total dietary fat below 30% of daily energy and avoid repeatedly heated fried oils", "WHO Healthy Diet", "https://www.who.int/news-room/fact-sheets/detail/healthy-diet")
            ]
        ),
        CuratedIngredientProfile(
            canonicalName: "Refined Wheat Flour (Maida)",
            chemicalName: "Endosperm wheat starch & gluten protein",
            aliases: ["maida", "refined wheat flour", "enriched flour", "all purpose flour", "wheat flour"],
            tier: .orange,
            whyGoodOrBad: "Quickly digestible carbohydrate source, but stripped of bran fiber, B-vitamins, and minerals.",
            bodyBenefits: "Provides fast carbohydrate energy and protein (gluten) when paired with fiber-rich meals.",
            harmsAndRisks: "High glycemic index spikes blood glucose and insulin; overconsumption contributes to weight gain and constipation.",
            findings: [
                Sources.who(.recommendation, "WHO Carbohydrate Guidance", "Recommends prioritizing whole grains over refined starches to maintain at least 25g daily fiber", "WHO Healthy Diet", "https://www.who.int/news-room/fact-sheets/detail/healthy-diet")
            ]
        ),
        CuratedIngredientProfile(
            canonicalName: "Maltodextrin",
            chemicalName: "Hydrolyzed D-glucose polysaccharide",
            aliases: ["maltodextrin", "corn starch", "modified starch", "tapioca starch", "potato starch"],
            tier: .orange,
            whyGoodOrBad: "Used as a thickener and flavor carrier; safe in trace amounts but spikes blood sugar faster than table sugar.",
            bodyBenefits: "Quickly absorbed carbohydrate useful only for intense athletic endurance fueling.",
            harmsAndRisks: "Very high glycemic index (85–105); frequent intake stresses blood sugar regulation and may reduce gut mucus protection.",
            findings: [
                Sources.fda(.recommendation, "Moderate intake if managing blood glucose or insulin resistance due to high glycemic response", "https://www.fda.gov/food/nutrition-facts-label/added-sugars-nutrition-facts-label")
            ]
        ),
        CuratedIngredientProfile(
            canonicalName: "Citric Acid",
            chemicalName: "2-Hydroxypropane-1,2,3-tricarboxylic acid • E330 / INS 330",
            aliases: ["citric acid", "e330", "ins 330", "330", "malic acid", "e296", "ins 296", "296", "acetic acid", "e260"],
            tier: .orange,
            whyGoodOrBad: "Common acidity regulator safe in small amounts, though manufactured industrial citric acid and excess acid erode tooth enamel.",
            bodyBenefits: "Natural citrate participates in the body's Krebs energy cycle and enhances mineral absorption.",
            harmsAndRisks: "Frequent acidic snacks erode tooth enamel and can aggravate acid reflux."
        ),

        // ==================== YELLOW: GOOD TO EAT, BUT AS EARLY AS POSSIBLE ====================
        CuratedIngredientProfile(
            canonicalName: "Cold-Pressed / Virgin Oil (Olive / Mustard / Coconut / Sesame)",
            chemicalName: "Unrefined plant polyphenols & unsaturated fatty acids",
            aliases: ["olive oil", "extra virgin", "cold pressed", "mustard oil", "sesame oil", "flaxseed oil", "coconut oil", "groundnut oil"],
            tier: .yellow,
            whyGoodOrBad: "Nutritious unrefined oil rich in antioxidants, but oxidizes and turns rancid over time—eat as fresh and early as possible.",
            bodyBenefits: "Rich in heart-healthy monounsaturated fats, polyphenols, and fat-soluble antioxidants that reduce inflammation.",
            harmsAndRisks: "If stored too long or eaten late past peak freshness, light/oxygen turns unsaturated fats into rancid lipid peroxides.",
            findings: [
                Sources.who(.recommendation, "WHO Healthy Diet", "Enjoy unsaturated plant oils in moderate portions and store away from heat/light so fats stay fresh", "WHO Healthy Diet", "https://www.who.int/news-room/fact-sheets/detail/healthy-diet")
            ]
        ),
        CuratedIngredientProfile(
            canonicalName: "Nuts & Tree Nuts (Almonds / Peanuts / Walnuts / Cashews / Flax / Chia)",
            chemicalName: "Natural plant proteins, unsaturated fatty acids & vitamin E (tocopherols)",
            aliases: [
                "tree nut", "tree nuts", "mixed nuts", "nuts",
                "almond", "almonds", "peanut", "peanuts", "walnut", "walnuts",
                "cashew", "cashews", "pistachio", "pistachios", "hazelnut", "hazelnuts",
                "pecan", "pecans", "macadamia", "brazil nut", "pine nut", "pine nuts",
                "flaxseed", "chia", "sesame seed", "sunflower seed", "pumpkin seed"
            ],
            tier: .yellow,
            whyGoodOrBad: "Nutrient-dense natural whole food packed with healthy fats, protein, and minerals. Eat early while fresh—natural unsaturated oils oxidize if stored too long.",
            bodyBenefits: "Supports heart, brain, and metabolic health via monounsaturated/omega-3 fats, vitamin E, magnesium, selenium, and plant protein.",
            harmsAndRisks: "Stale or poorly stored nuts turn rancid and can develop moisture-related mold (aflatoxins) if eaten late; avoid only if you have a tree-nut or peanut allergy.",
            findings: [
                Sources.fda(.recommendation, "Major food allergen declaration required; healthy daily handful (~28–30g) recommended for non-allergic individuals", "https://www.fda.gov/food/food-labeling-nutrition/food-allergies")
            ]
        ),
        CuratedIngredientProfile(
            canonicalName: "Whole Wheat Flour (Atta) / Wheat Germ / Bran",
            chemicalName: "Whole-grain wheat carbohydrates, germ lipids & insoluble fiber",
            aliases: ["whole wheat", "atta", "wheat germ", "wheat bran", "whole grain"],
            tier: .yellow,
            whyGoodOrBad: "Whole grain full of fiber and B-vitamins, but natural wheat-germ oils oxidize over months—eat fresh/early rather than stale.",
            bodyBenefits: "Improves gut motility, steadies blood sugar absorption, and supplies iron, magnesium, and B-vitamins.",
            harmsAndRisks: "Natural germ oils degrade if stored too long in heat/humidity; best consumed early."
        ),
        CuratedIngredientProfile(
            canonicalName: "Probiotic / Fermented Dairy (Curd / Yogurt / Cultures)",
            chemicalName: "Live Lactobacillus / Bifidobacterium cultures",
            aliases: ["yogurt", "curd", "probiotic", "lactobacillus", "bifidobacterium", "kefir", "buttermilk"],
            tier: .yellow,
            whyGoodOrBad: "Live beneficial bacteria thrive early in shelf life and gradually die off or over-acidify if consumed late.",
            bodyBenefits: "Strengthens gut microbiome diversity, aids lactose digestion, and supports mucosal immunity.",
            harmsAndRisks: "Perishable live product; late consumption reduces live probiotic count and increases spoilage risk."
        ),

        // ==================== GREEN: GOOD TO EAT ====================
        CuratedIngredientProfile(
            canonicalName: "Potato",
            chemicalName: "Solanum tuberosum tuber starch, potassium & vitamin C",
            aliases: ["potato", "potatoes", "aloo"],
            tier: .green,
            whyGoodOrBad: "Whole natural vegetable rich in potassium, vitamin C, and resistant starch (when not heavily deep-fried).",
            bodyBenefits: "Provides clean energy, heart-supporting potassium, vitamin B6, and gut-friendly resistant starch.",
            harmsAndRisks: nil
        ),
        CuratedIngredientProfile(
            canonicalName: "Whole Millets / Oats / Brown Rice / Quinoa / Corn",
            chemicalName: "Complex whole-grain polysaccharides & dietary fiber",
            aliases: ["oats", "millet", "ragi", "jowar", "bajra", "quinoa", "brown rice", "rice", "corn", "maize"],
            tier: .green,
            whyGoodOrBad: "Wholesome natural grain supplying steady energy, minerals, and dietary fiber.",
            bodyBenefits: "Supports sustained blood glucose release, healthy digestion, and heart health via soluble and insoluble fibers.",
            harmsAndRisks: nil
        ),
        CuratedIngredientProfile(
            canonicalName: "Turmeric",
            chemicalName: "Curcuma longa (Curcuminoids)",
            aliases: ["turmeric", "haldi", "curcumin"],
            tier: .green,
            whyGoodOrBad: "Potent natural culinary spice with anti-inflammatory and antioxidant properties.",
            bodyBenefits: "Curcuminoids help modulate inflammatory pathways, combat oxidative stress, and support joint and digestive wellness.",
            harmsAndRisks: nil
        ),
        CuratedIngredientProfile(
            canonicalName: "Garlic & Onion",
            chemicalName: "Allium organosulfur compounds (Allicin / Quercetin)",
            aliases: ["garlic", "onion", "dehydrated onion", "dehydrated garlic", "onion powder", "garlic powder"],
            tier: .green,
            whyGoodOrBad: "Natural Allium vegetables packed with prebiotic fibers and cardioprotective sulfur compounds.",
            bodyBenefits: "Quercetin and allicin support immune defenses, healthy blood pressure, and beneficial gut bacteria.",
            harmsAndRisks: nil
        ),
        CuratedIngredientProfile(
            canonicalName: "Natural Spices & Herbs (Chilli, Pepper, Cumin, Coriander, Ginger)",
            chemicalName: "Natural phytochemicals (Capsaicin, Piperine, Gingerols)",
            aliases: ["chilli", "chili", "paprika", "black pepper", "pepper", "cumin", "coriander", "ginger", "cardamom", "cinnamon", "clove", "oregano", "basil", "spices"],
            tier: .green,
            whyGoodOrBad: "Natural culinary herbs and spices rich in antioxidants, micronutrients, and digestive phytonutrients.",
            bodyBenefits: "Boosts antioxidant intake, aids digestive enzyme secretion, and adds flavor without synthetic additives.",
            harmsAndRisks: nil
        ),
        CuratedIngredientProfile(
            canonicalName: "Water",
            chemicalName: "Dihydrogen monoxide (H₂O)",
            aliases: ["water", "purified water", "aqua"],
            tier: .green,
            whyGoodOrBad: "Essential hydration medium with zero calories or additives.",
            bodyBenefits: "Supports circulation, temperature regulation, nutrient transport, and kidney filtration.",
            harmsAndRisks: nil
        )
    ]

    static func findMatch(name: String, additiveCode: String?) -> CuratedIngredientProfile? {
        let normalizedName = name.lowercased().trimmingCharacters(in: .whitespacesAndNewlines)
        let normalizedCode = additiveCode?.lowercased().replacingOccurrences(of: "-", with: " ").trimmingCharacters(in: .whitespacesAndNewlines)

        if let code = normalizedCode, !code.isEmpty {
            let bareDigits = code
                .replacingOccurrences(of: "ins ", with: "")
                .replacingOccurrences(of: "e ", with: "")
                .trimmingCharacters(in: .whitespacesAndNewlines)
            if let byCode = profiles.first(where: { profile in
                profile.aliases.contains { $0 == code || $0 == bareDigits }
            }) {
                return byCode
            }
        }

        let sortedPairs = profiles.flatMap { profile in
            profile.aliases.map { (profile, $0) }
        }.sorted { $0.1.count > $1.1.count }

        return sortedPairs.first { (_, alias) in
            normalizedName == alias || (alias.count >= 4 && normalizedName.contains(alias))
        }?.0
    }
}
