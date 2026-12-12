import UIKit

struct PixelCropBounds: Equatable {
    let x: Int
    let y: Int
    let width: Int
    let height: Int
}

enum ImageCropUtils {

    static func normalizedUp(_ image: UIImage, maxDimension: CGFloat = 1920) -> UIImage {
        let size = image.size
        guard size.width > 0, size.height > 0 else { return image }

        let largest = max(size.width, size.height)
        let scaleFactor = largest > maxDimension ? (maxDimension / largest) : 1.0
        let targetSize = CGSize(
            width: max(1, floor(size.width * scaleFactor)),
            height: max(1, floor(size.height * scaleFactor))
        )

        if image.imageOrientation == .up && scaleFactor == 1.0 {
            return image
        }

        let format = UIGraphicsImageRendererFormat.default()
        format.scale = 1.0
        let renderer = UIGraphicsImageRenderer(size: targetSize, format: format)
        return renderer.image { _ in
            image.draw(in: CGRect(origin: .zero, size: targetSize))
        }
    }

    static func computeNormalizedCropBounds(
        imageWidth: Int,
        imageHeight: Int,
        normLeft: CGFloat,
        normTop: CGFloat,
        normRight: CGFloat,
        normBottom: CGFloat
    ) -> PixelCropBounds {
        let safeW = max(imageWidth, 1)
        let safeH = max(imageHeight, 1)

        let l = min(max(normLeft, 0), 0.95)
        let t = min(max(normTop, 0), 0.95)
        let r = min(max(normRight, l + 0.05), 1)
        let b = min(max(normBottom, t + 0.05), 1)

        let pxLeft = min(max(Int(round(l * CGFloat(safeW))), 0), safeW - 1)
        let pxTop = min(max(Int(round(t * CGFloat(safeH))), 0), safeH - 1)
        let pxRight = min(max(Int(round(r * CGFloat(safeW))), pxLeft + 1), safeW)
        let pxBottom = min(max(Int(round(b * CGFloat(safeH))), pxTop + 1), safeH)

        return PixelCropBounds(
            x: pxLeft,
            y: pxTop,
            width: max(pxRight - pxLeft, 1),
            height: max(pxBottom - pxTop, 1)
        )
    }

    static func cropNormalized(
        _ image: UIImage,
        left: CGFloat,
        top: CGFloat,
        right: CGFloat,
        bottom: CGFloat
    ) -> UIImage {
        let upright = normalizedUp(image)
        guard let cgImage = upright.cgImage else { return upright }

        let bounds = computeNormalizedCropBounds(
            imageWidth: cgImage.width,
            imageHeight: cgImage.height,
            normLeft: left,
            normTop: top,
            normRight: right,
            normBottom: bottom
        )

        let rect = CGRect(x: bounds.x, y: bounds.y, width: bounds.width, height: bounds.height)
        guard let cropped = cgImage.cropping(to: rect) else { return upright }
        return UIImage(cgImage: cropped, scale: 1.0, orientation: .up)
    }

    static func upscaledForOcrIfNeeded(_ image: UIImage) -> UIImage {
        guard let cg = image.cgImage else { return image }
        let w = cg.width
        let h = cg.height
        let minSide = max(min(w, h), 1)

        let targetSize: CGSize?
        if minSide < 48 {
            let factor = max(64.0 / CGFloat(minSide), 2.0)
            targetSize = CGSize(
                width: min(max(CGFloat(w) * factor, 48), 1920),
                height: min(max(CGFloat(h) * factor, 48), 1920)
            )
        } else if w <= 600 || h <= 240 {
            targetSize = CGSize(
                width: min(CGFloat(w) * 2, 1920),
                height: min(CGFloat(h) * 2, 1920)
            )
        } else {
            targetSize = nil
        }

        guard let size = targetSize else { return image }
        let format = UIGraphicsImageRendererFormat.default()
        format.scale = 1.0
        return UIGraphicsImageRenderer(size: size, format: format).image { _ in
            image.draw(in: CGRect(origin: .zero, size: size))
        }
    }
}
