import XCTest
@testable import FoodContentScanner

final class IngredientParserTests: XCTestCase {

    func testExtractIngredientsSection() {
        let raw = """
        LAY'S CLASSIC SALTED
        INGREDIENTS: Potato (90%), Edible Vegetable Oil (Palmolein Oil) (8%), Iodised Salt.
        NUTRITION INFORMATION per 100g: Energy 535 kcal, Protein 6.9g
        """
        let section = IngredientParser.extractIngredientsSection(raw)
        XCTAssertTrue(section.hasPrefix("Potato (90%)"))
        XCTAssertFalse(section.contains("NUTRITION"))
    }

    func testParseIngredientsWithNestedPercentagesAndSubIngredients() {
        let section = "Potato (62%), Edible Vegetable Oil (Palmolein Oil) (28%), Seasoning 10% (Iodised Salt, Sugar, Flavour Enhancers (INS 621, 627), Titanium Dioxide E171)"
        let parsed = IngredientParser.parseIngredients(section)

        let potato = parsed.first { $0.displayName.localizedCaseInsensitiveContains("Potato") }
        XCTAssertNotNil(potato)
        XCTAssertEqual(potato?.percentage ?? 0, 62.0, accuracy: 0.01)

        let oil = parsed.first { $0.displayName.localizedCaseInsensitiveContains("Vegetable Oil") }
        XCTAssertNotNil(oil)
        XCTAssertEqual(oil?.percentage ?? 0, 28.0, accuracy: 0.01)

        let seasoning = parsed.first { $0.displayName.localizedCaseInsensitiveContains("Seasoning") }
        XCTAssertNotNil(seasoning)
        XCTAssertEqual(seasoning?.percentage ?? 0, 10.0, accuracy: 0.01)

        let msg = parsed.first { $0.additiveCode == "INS 621" }
        XCTAssertNotNil(msg)
        XCTAssertNil(msg?.percentage)

        let tdo = parsed.first { $0.additiveCode == "E 171" }
        XCTAssertNotNil(tdo)
    }

    func testKnowledgeBaseSeparatesBansRestrictionsAndRecommendations() {
        let sugar = IngredientKnowledgeBase.findMatch(name: "Sugar", additiveCode: nil)!
        XCTAssertEqual(sugar.tier, .orange)
        XCTAssertTrue(sugar.findings.filter { $0.category == .ban }.isEmpty)
        XCTAssertTrue(sugar.findings.filter { $0.category == .restriction }.isEmpty)
        XCTAssertFalse(sugar.findings.filter { $0.category == .recommendation }.isEmpty)

        let tbhq = IngredientKnowledgeBase.findMatch(name: "TBHQ", additiveCode: "INS 319")!
        XCTAssertEqual(tbhq.tier, .red)
        XCTAssertTrue(tbhq.findings.contains { $0.category == .ban && $0.authority.contains("Japan") })
        XCTAssertTrue(tbhq.findings.contains { $0.category == .restriction && $0.authority.contains("FDA") })
        XCTAssertFalse(tbhq.findings.filter { $0.category == .recommendation }.isEmpty)
    }

    func testConsensusEngineTurmericAndTreeNutsRegression() {
        let turmeric = IngredientKnowledgeBase.findMatch(name: "Turmeric", additiveCode: nil)!
        let turmericOutcome = IngredientConsensusEngine.evaluate(
            curated: turmeric,
            evidence: MultiSourceEvidence(
                ingredientName: "Turmeric",
                additiveCode: nil,
                wikipediaSummary: "Turmeric is a flowering plant and culinary spice.",
                pass2RegulatorySnippet: "In India, FSSAI banned metanil yellow adulteration in turmeric powder."
            )
        )
        XCTAssertEqual(turmericOutcome.tier, .green)
        XCTAssertTrue(turmericOutcome.bans.isEmpty)

        let nutOutcome = IngredientConsensusEngine.evaluate(
            curated: nil,
            evidence: MultiSourceEvidence(
                ingredientName: "Brazil Nut Flour",
                additiveCode: nil,
                wikipediaSummary: "Brazil nut is an edible tree nut seed rich in protein, healthy fats, selenium, and vitamins.",
                pass2RegulatorySnippet: "Tree nuts are banned in some schools due to severe allergy and anaphylaxis risks."
            )
        )
        XCTAssertEqual(nutOutcome.tier, .yellow)
        XCTAssertTrue(nutOutcome.bans.isEmpty)
    }

    func testMergeAndDeduplicateAcrossMultiplePhotos() {
        let p1 = IngredientParser.parseIngredients(
            IngredientParser.extractIngredientsSection("INGREDIENTS: Potato (62%), Edible Vegetable Oil (Palmolein Oil) (28%), Iodised Salt, Sugar")
        )
        let p2 = IngredientParser.parseIngredients("Sugar (5%), Iodised Salt, Turmeric, Flavour Enhancer (INS 621), Potatoes")
        let dedup = IngredientParser.mergeAndDeduplicate([p1, p2])

        XCTAssertEqual(dedup.duplicatesRemoved, 3)
        XCTAssertEqual(dedup.ingredients.filter { $0.displayName.localizedCaseInsensitiveContains("Salt") }.count, 1)
        let sugar = dedup.ingredients.first { $0.displayName.localizedCaseInsensitiveContains("Sugar") }
        XCTAssertEqual(sugar?.percentage ?? 0, 5.0, accuracy: 0.01)
    }

    func testFromEditedEntryAndMealTiming() {
        let edited = IngredientParser.fromEditedEntry(name: "Turmeric Powder", percentageText: "12.5%")
        XCTAssertEqual(edited?.displayName, "Turmeric Powder")
        XCTAssertEqual(edited?.percentage ?? 0, 12.5, accuracy: 0.01)

        let bounds = ImageCropUtils.computeNormalizedCropBounds(
            imageWidth: 1000, imageHeight: 2000,
            normLeft: 0.1, normTop: 0.25, normRight: 0.9, normBottom: 0.75
        )
        XCTAssertEqual(bounds, PixelCropBounds(x: 100, y: 500, width: 800, height: 1000))
    }
}
