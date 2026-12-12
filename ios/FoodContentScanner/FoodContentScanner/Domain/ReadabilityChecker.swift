import UIKit

enum ReadabilityChecker {

    private static let minWidth = 48
    private static let minHeight = 36
    private static let minBrightness = 20.0
    private static let maxBrightness = 248.0
    private static let minEdgeSharpness = 3.8

    static func diagnoseUnreadableImage(_ image: UIImage) -> ReadabilityResult? {
        guard let cgImage = image.cgImage else { return nil }
        let width = cgImage.width
        let height = cgImage.height

        if width < minWidth || height < minHeight {
            return ReadabilityResult(
                isReadable: false,
                reasonTitle: "Cropped Area Too Small",
                reasonMessage: "We couldn't read text from such a tiny crop. Widen the crop box or retake the photo closer to the ingredients list."
            )
        }

        let sampleW = min(max(width, 48), 160)
        let sampleH = min(max(Int(Double(height) / Double(width) * Double(sampleW)), 32), 240)
        var pixels = [UInt8](repeating: 0, count: sampleW * sampleH * 4)

        guard let colorSpace = CGColorSpace(name: CGColorSpace.sRGB),
              let ctx = CGContext(
                data: &pixels,
                width: sampleW,
                height: sampleH,
                bitsPerComponent: 8,
                bytesPerRow: sampleW * 4,
                space: colorSpace,
                bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue
              ) else {
            return nil
        }
        ctx.draw(cgImage, in: CGRect(x: 0, y: 0, width: sampleW, height: sampleH))

        var lum = [Double](repeating: 0, count: sampleW * sampleH)
        var brightnessSum = 0.0
        for i in 0..<(sampleW * sampleH) {
            let offset = i * 4
            let y = 0.299 * Double(pixels[offset]) + 0.587 * Double(pixels[offset + 1]) + 0.114 * Double(pixels[offset + 2])
            lum[i] = y
            brightnessSum += y
        }

        let avgBrightness = brightnessSum / Double(sampleW * sampleH)
        if avgBrightness < minBrightness {
            return ReadabilityResult(
                isReadable: false,
                reasonTitle: "Photo Too Dark",
                reasonMessage: "Couldn't read text because there isn't enough light. Turn on the flash or move to a brighter area and retake."
            )
        }
        if avgBrightness > maxBrightness {
            return ReadabilityResult(
                isReadable: false,
                reasonTitle: "Photo Overexposed",
                reasonMessage: "Couldn't read text because glare or bright reflection is washing out the label. Tilt the packet slightly and retake."
            )
        }

        var gradientSum = 0.0
        var count = 0
        for y in 1..<(sampleH - 1) {
            let row = y * sampleW
            for x in 1..<(sampleW - 1) {
                let gx = abs(lum[row + x + 1] - lum[row + x - 1])
                let gy = abs(lum[(y + 1) * sampleW + x] - lum[(y - 1) * sampleW + x])
                gradientSum += (gx + gy) * 0.5
                count += 1
            }
        }
        let sharpness = count > 0 ? gradientSum / Double(count) : 0.0
        if sharpness < minEdgeSharpness {
            return ReadabilityResult(
                isReadable: false,
                reasonTitle: "Photo Is Too Blurry",
                reasonMessage: "Couldn't read text because the edges look out of focus or motion-blurred. Hold steady and retake."
            )
        }

        return nil
    }

    static func checkOcrTextReadability(_ ocrText: String) -> ReadabilityResult {
        let trimmed = ocrText.trimmingCharacters(in: .whitespacesAndNewlines)
        if trimmed.count < 12 {
            return ReadabilityResult(
                isReadable: false,
                reasonTitle: "Text Not Readable",
                reasonMessage: "No readable ingredients text was detected in this selection. Try widening the crop box or retaking the photo closer.",
                extractedText: trimmed
            )
        }

        let regex = try? NSRegularExpression(pattern: #"[A-Za-z]{3,}"#)
        let wordMatches = regex?.numberOfMatches(in: trimmed, range: NSRange(trimmed.startIndex..., in: trimmed)) ?? 0
        if wordMatches < 2 {
            return ReadabilityResult(
                isReadable: false,
                reasonTitle: "Label Text Unclear",
                reasonMessage: "Couldn't read clear ingredient words from this image. Adjust the crop box or retake the photo.",
                extractedText: trimmed
            )
        }

        let alphaDigits = trimmed.unicodeScalars.filter { CharacterSet.alphanumerics.contains($0) }.count
        let nonWhitespace = max(trimmed.unicodeScalars.filter { !CharacterSet.whitespacesAndNewlines.contains($0) }.count, 1)
        if Double(alphaDigits) / Double(nonWhitespace) < 0.45 {
            return ReadabilityResult(
                isReadable: false,
                reasonTitle: "Garbled Text Detected",
                reasonMessage: "Lighting or angle caused distorted characters. Adjust the crop or flatten the packet and retake.",
                extractedText: trimmed
            )
        }

        return ReadabilityResult(
            isReadable: true,
            reasonTitle: "Readable",
            reasonMessage: "Ingredients text captured successfully.",
            extractedText: trimmed
        )
    }
}
