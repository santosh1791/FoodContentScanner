import SwiftUI

struct CropImageView: View {
    let image: UIImage
    @Binding var cropRect: NormalizedCropRect

    private enum DragHandle {
        case topLeft, topRight, bottomLeft, bottomRight
        case topEdge, bottomEdge, leftEdge, rightEdge
        case moveBox, none
    }

    @State private var activeHandle: DragHandle = .none
    @State private var dragStartCrop: NormalizedCropRect?

    var body: some View {
        GeometryReader { geo in
            let containerW = max(geo.size.width, 1)
            let containerH = max(geo.size.height, 1)
            let imgW = max(image.size.width, 1)
            let imgH = max(image.size.height, 1)

            let scale = min(containerW / imgW, containerH / imgH)
            let dispW = max(imgW * scale, 1)
            let dispH = max(imgH * scale, 1)
            let imgLeft = (containerW - dispW) / 2
            let imgTop = (containerH - dispH) / 2

            let cl = imgLeft + cropRect.left * dispW
            let ct = imgTop + cropRect.top * dispH
            let cr = imgLeft + cropRect.right * dispW
            let cb = imgTop + cropRect.bottom * dispH
            let cw = cr - cl
            let ch = cb - ct

            ZStack(alignment: .topLeading) {
                Image(uiImage: image)
                    .resizable()
                    .scaledToFit()
                    .frame(width: containerW, height: containerH)

                Canvas { ctx, _ in
                    // Dim outside selection
                    var outerPath = Path(CGRect(x: imgLeft, y: imgTop, width: dispW, height: dispH))
                    let innerRect = CGRect(x: cl, y: ct, width: cw, height: ch)
                    outerPath.addRect(innerRect)
                    ctx.fill(outerPath, with: .color(.black.opacity(0.56)), style: FillStyle(eoFill: true))

                    let accent = Color(red: 0x4A / 255, green: 0xDE / 255, blue: 0x80 / 255)
                    ctx.stroke(Path(innerRect), with: .color(accent), lineWidth: 2.5)

                    // 3x3 guide grid
                    for i in 1...2 {
                        let gx = cl + cw * CGFloat(i) / 3.0
                        let gy = ct + ch * CGFloat(i) / 3.0
                        var vLine = Path()
                        vLine.move(to: CGPoint(x: gx, y: ct))
                        vLine.addLine(to: CGPoint(x: gx, y: cb))
                        ctx.stroke(vLine, with: .color(.white.opacity(0.28)), lineWidth: 1)

                        var hLine = Path()
                        hLine.move(to: CGPoint(x: cl, y: gy))
                        hLine.addLine(to: CGPoint(x: cr, y: gy))
                        ctx.stroke(hLine, with: .color(.white.opacity(0.28)), lineWidth: 1)
                    }

                    // Corner L-handles
                    let arm = min(22, min(cw, ch) * 0.25)
                    let handleStyle = StrokeStyle(lineWidth: 5, lineCap: .round)
                    let corners: [(CGPoint, CGPoint, CGPoint)] = [
                        (CGPoint(x: cl + arm, y: ct), CGPoint(x: cl, y: ct), CGPoint(x: cl, y: ct + arm)),
                        (CGPoint(x: cr - arm, y: ct), CGPoint(x: cr, y: ct), CGPoint(x: cr, y: ct + arm)),
                        (CGPoint(x: cl + arm, y: cb), CGPoint(x: cl, y: cb), CGPoint(x: cl, y: cb - arm)),
                        (CGPoint(x: cr - arm, y: cb), CGPoint(x: cr, y: cb), CGPoint(x: cr, y: cb - arm))
                    ]
                    for (p1, p2, p3) in corners {
                        var p = Path()
                        p.move(to: p1)
                        p.addLine(to: p2)
                        p.addLine(to: p3)
                        ctx.stroke(p, with: .color(accent), style: handleStyle)
                    }
                }
                .contentShape(Rectangle())
                .gesture(
                    DragGesture(minimumDistance: 0)
                        .onChanged { value in
                            if dragStartCrop == nil {
                                dragStartCrop = cropRect
                                activeHandle = detectHandle(
                                    point: value.startLocation,
                                    cl: cl, ct: ct, cr: cr, cb: cb
                                )
                            }
                            guard let base = dragStartCrop, activeHandle != .none else { return }

                            let dx = value.translation.width / dispW
                            let dy = value.translation.height / dispH
                            let minSpan: CGFloat = 0.10

                            var next = base
                            switch activeHandle {
                            case .topLeft:
                                next.left = min(max(base.left + dx, 0), base.right - minSpan)
                                next.top = min(max(base.top + dy, 0), base.bottom - minSpan)
                            case .topRight:
                                next.right = max(min(base.right + dx, 1), base.left + minSpan)
                                next.top = min(max(base.top + dy, 0), base.bottom - minSpan)
                            case .bottomLeft:
                                next.left = min(max(base.left + dx, 0), base.right - minSpan)
                                next.bottom = max(min(base.bottom + dy, 1), base.top + minSpan)
                            case .bottomRight:
                                next.right = max(min(base.right + dx, 1), base.left + minSpan)
                                next.bottom = max(min(base.bottom + dy, 1), base.top + minSpan)
                            case .topEdge:
                                next.top = min(max(base.top + dy, 0), base.bottom - minSpan)
                            case .bottomEdge:
                                next.bottom = max(min(base.bottom + dy, 1), base.top + minSpan)
                            case .leftEdge:
                                next.left = min(max(base.left + dx, 0), base.right - minSpan)
                            case .rightEdge:
                                next.right = max(min(base.right + dx, 1), base.left + minSpan)
                            case .moveBox:
                                let w = base.right - base.left
                                let h = base.bottom - base.top
                                let nl = min(max(base.left + dx, 0), 1 - w)
                                let nt = min(max(base.top + dy, 0), 1 - h)
                                next = NormalizedCropRect(left: nl, top: nt, right: nl + w, bottom: nt + h)
                            case .none:
                                break
                            }
                            cropRect = next
                        }
                        .onEnded { _ in
                            activeHandle = .none
                            dragStartCrop = nil
                        }
                )
            }
        }
    }

    private func detectHandle(point: CGPoint, cl: CGFloat, ct: CGFloat, cr: CGFloat, cb: CGFloat) -> DragHandle {
        let cornerRadius: CGFloat = 34
        let edgeRadius: CGFloat = 24

        if hypot(point.x - cl, point.y - ct) <= cornerRadius { return .topLeft }
        if hypot(point.x - cr, point.y - ct) <= cornerRadius { return .topRight }
        if hypot(point.x - cl, point.y - cb) <= cornerRadius { return .bottomLeft }
        if hypot(point.x - cr, point.y - cb) <= cornerRadius { return .bottomRight }
        if abs(point.y - ct) <= edgeRadius && point.x >= cl && point.x <= cr { return .topEdge }
        if abs(point.y - cb) <= edgeRadius && point.x >= cl && point.x <= cr { return .bottomEdge }
        if abs(point.x - cl) <= edgeRadius && point.y >= ct && point.y <= cb { return .leftEdge }
        if abs(point.x - cr) <= edgeRadius && point.y >= ct && point.y <= cb { return .rightEdge }
        if point.x >= cl && point.x <= cr && point.y >= ct && point.y <= cb { return .moveBox }
        return .none
    }
}
