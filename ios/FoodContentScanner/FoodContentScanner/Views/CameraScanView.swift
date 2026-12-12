import AVFoundation
import PhotosUI
import SwiftUI

struct CameraScanView: View {
    @ObservedObject var viewModel: ScannerViewModel

    @State private var permissionStatus: AVAuthorizationStatus = AVCaptureDevice.authorizationStatus(for: .video)
    @State private var selectedPhotoItem: PhotosPickerItem?
    @State private var flashEnabled = false
    @State private var triggerCapture = false

    var body: some View {
        ZStack {
            if let active = viewModel.activePhoto, let activeIdx = viewModel.activePhotoIndex {
                cropReviewView(activePhoto: active, activeIndex: activeIdx)
            } else if permissionStatus == .authorized {
                liveCameraView
            } else {
                cameraPermissionView
            }

            if viewModel.isAnalyzing {
                analyzingOverlay
            }
        }
        .onAppear {
            permissionStatus = AVCaptureDevice.authorizationStatus(for: .video)
            if permissionStatus == .notDetermined {
                AVCaptureDevice.requestAccess(for: .video) { granted in
                    DispatchQueue.main.async {
                        permissionStatus = granted ? .authorized : .denied
                    }
                }
            }
        }
        .onChange(of: selectedPhotoItem) { newItem in
            guard let newItem else { return }
            Task {
                if let data = try? await newItem.loadTransferable(type: Data.self),
                   let img = UIImage(data: data) {
                    viewModel.onPhotoCapturedForReview(img)
                }
                selectedPhotoItem = nil
            }
        }
        .alert(
            viewModel.readabilityPopup?.reasonTitle ?? "Photo Not Readable",
            isPresented: Binding(
                get: { viewModel.readabilityPopup != nil },
                set: { if !$0 { viewModel.dismissReadabilityPopupToAdjustCrop() } }
            )
        ) {
            Button("Retake Photo", role: .destructive) {
                viewModel.dismissReadabilityPopupAndRetake()
            }
            Button("Adjust Crop", role: .cancel) {
                viewModel.resetCropToOriginal()
                viewModel.dismissReadabilityPopupToAdjustCrop()
            }
        } message: {
            Text(viewModel.readabilityPopup?.reasonMessage ?? "")
        }
    }

    // MARK: - Live Camera (Stops automatically when activePhoto != nil)
    private var liveCameraView: some View {
        ZStack {
            CameraPreviewRepresentable(
                flashEnabled: $flashEnabled,
                triggerCapture: $triggerCapture,
                onCaptured: { img in
                    viewModel.onPhotoCapturedForReview(img)
                }
            )
            .ignoresSafeArea()

            // Green viewfinder frame
            GeometryReader { geo in
                let boxW = geo.size.width * 0.84
                let boxH = geo.size.height * 0.34
                let left = (geo.size.width - boxW) / 2
                let top = (geo.size.height - boxH) / 2.2
                ZStack {
                    Color.black.opacity(0.42)
                    RoundedRectangle(cornerRadius: 16)
                        .frame(width: boxW, height: boxH)
                        .position(x: left + boxW / 2, y: top + boxH / 2)
                        .blendMode(.destinationOut)
                }
                .compositingGroup()
                .allowsHitTesting(false)

                RoundedRectangle(cornerRadius: 16)
                    .stroke(Color(red: 0x4A / 255, green: 0xDE / 255, blue: 0x80 / 255), lineWidth: 2.5)
                    .frame(width: boxW, height: boxH)
                    .position(x: left + boxW / 2, y: top + boxH / 2)
                    .allowsHitTesting(false)
            }
            .ignoresSafeArea()

            VStack {
                VStack(spacing: 10) {
                    HStack {
                        HStack(spacing: 8) {
                            Button {
                                viewModel.backToHistoryHome()
                            } label: {
                                Image(systemName: "chevron.left")
                                    .foregroundStyle(.white)
                                    .frame(width: 40, height: 40)
                                    .background(.black.opacity(0.55))
                                    .clipShape(Circle())
                            }

                            Text("New Scan")
                                .font(.subheadline)
                                .fontWeight(.bold)
                                .foregroundStyle(.white)
                                .padding(.horizontal, 14)
                                .padding(.vertical, 8)
                                .background(.black.opacity(0.55))
                                .clipShape(Capsule())
                        }

                        Spacer()

                        HStack(spacing: 8) {
                            Button {
                                viewModel.runSampleScan()
                            } label: {
                                Label("Demo", systemImage: "sparkles")
                                    .font(.caption)
                                    .fontWeight(.semibold)
                                    .foregroundStyle(.white)
                                    .padding(.horizontal, 12)
                                    .padding(.vertical, 8)
                                    .background(.black.opacity(0.55))
                                    .clipShape(Capsule())
                            }

                            Button {
                                flashEnabled.toggle()
                            } label: {
                                Image(systemName: flashEnabled ? "bolt.fill" : "bolt.slash.fill")
                                    .foregroundStyle(flashEnabled ? .yellow : .white)
                                    .frame(width: 40, height: 40)
                                    .background(.black.opacity(0.55))
                                    .clipShape(Circle())
                            }
                        }
                    }

                    if !viewModel.queuedPhotos.isEmpty {
                        HStack(spacing: 10) {
                            Image(systemName: "photo.stack.fill")
                                .foregroundStyle(Color(red: 0x86 / 255, green: 0xEF / 255, blue: 0xAC / 255))
                            Text("Multi-Photo Mode (\(viewModel.queuedPhotos.count) captured): Capture ALL remaining ingredients across photos. Duplicate items will be removed automatically.")
                                .font(.caption)
                                .fontWeight(.medium)
                                .foregroundStyle(.white)
                        }
                        .padding(12)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .background(Color(red: 0x14 / 255, green: 0x53 / 255, blue: 0x2D / 255).opacity(0.92))
                        .overlay(
                            RoundedRectangle(cornerRadius: 14)
                                .stroke(Color(red: 0x4A / 255, green: 0xDE / 255, blue: 0x80 / 255), lineWidth: 1)
                        )
                        .clipShape(RoundedRectangle(cornerRadius: 14))
                    }
                }
                .padding(.horizontal, 16)
                .padding(.top, 8)

                Spacer()

                VStack(spacing: 18) {
                    Text(viewModel.queuedPhotos.isEmpty
                         ? "Frame the Ingredients box • Crop & add more photos next"
                         : "Snap the next part of the ingredients list")
                        .font(.caption)
                        .foregroundStyle(.white)
                        .padding(.horizontal, 16)
                        .padding(.vertical, 8)
                        .background(.black.opacity(0.6))
                        .clipShape(Capsule())

                    HStack(spacing: 36) {
                        PhotosPicker(selection: $selectedPhotoItem, matching: .images) {
                            Image(systemName: "photo.on.rectangle")
                                .font(.title3)
                                .foregroundStyle(.white)
                                .frame(width: 54, height: 54)
                                .background(.black.opacity(0.6))
                                .clipShape(Circle())
                                .overlay(Circle().stroke(.white.opacity(0.3), lineWidth: 1))
                        }

                        Button {
                            triggerCapture = true
                        } label: {
                            Image(systemName: "camera.fill")
                                .font(.title)
                                .foregroundStyle(.black)
                                .frame(width: 78, height: 78)
                                .background(.white)
                                .clipShape(Circle())
                                .overlay(
                                    Circle().stroke(Color(red: 0x4A / 255, green: 0xDE / 255, blue: 0x80 / 255), lineWidth: 4)
                                )
                        }
                        .disabled(viewModel.isAnalyzing)

                        if !viewModel.queuedPhotos.isEmpty {
                            Button {
                                viewModel.openQueuedPhotosReview()
                            } label: {
                                VStack(spacing: 2) {
                                    Text("Review")
                                        .font(.caption)
                                        .fontWeight(.bold)
                                    Text("\(viewModel.queuedPhotos.count) photo(s)")
                                        .font(.caption2)
                                }
                                .foregroundStyle(.white)
                                .padding(.horizontal, 12)
                                .padding(.vertical, 8)
                                .background(Color.green)
                                .clipShape(RoundedRectangle(cornerRadius: 14))
                            }
                        } else {
                            Color.clear.frame(width: 54, height: 54)
                        }
                    }
                }
                .padding(.bottom, 24)
            }
        }
    }

    // MARK: - Post-Capture Multi-Photo Crop & Review Screen
    private func cropReviewView(activePhoto: QueuedPhotoItem, activeIndex: Int) -> some View {
        let canReset = activePhoto.cropAppliedCount > 0 || activePhoto.cropRect != .defaultIngredients

        return VStack(spacing: 0) {
            HStack {
                VStack(alignment: .leading, spacing: 2) {
                    Text(viewModel.queuedPhotos.count > 1
                         ? "Crop Photo \(activeIndex + 1) of \(viewModel.queuedPhotos.count)"
                         : "Crop Ingredients Box")
                        .font(.headline)
                        .foregroundStyle(.white)
                    Text("Camera stopped • Narrow each photo to ingredients only")
                        .font(.caption2)
                        .foregroundStyle(Color(red: 0x86 / 255, green: 0xEF / 255, blue: 0xAC / 255))
                }
                Spacer()
                Button {
                    viewModel.resetCropToOriginal()
                } label: {
                    Label("Reset", systemImage: "arrow.counterclockwise")
                        .font(.subheadline)
                        .foregroundStyle(canReset ? .white : .white.opacity(0.4))
                }
                .disabled(!canReset || viewModel.isAnalyzing)
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 10)

            if viewModel.queuedPhotos.count > 1 {
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 8) {
                        ForEach(Array(viewModel.queuedPhotos.enumerated()), id: \.element.id) { idx, item in
                            let selected = idx == activeIndex
                            HStack(spacing: 6) {
                                Image(uiImage: item.currentImage)
                                    .resizable()
                                    .scaledToFill()
                                    .frame(width: 30, height: 30)
                                    .clipShape(RoundedRectangle(cornerRadius: 6))
                                Text("Photo \(idx + 1)")
                                    .font(.caption)
                                    .fontWeight(selected ? .bold : .medium)
                                    .foregroundStyle(.white)
                                Button {
                                    viewModel.removeQueuedPhoto(index: idx)
                                } label: {
                                    Image(systemName: "xmark")
                                        .font(.caption2)
                                        .foregroundStyle(.white.opacity(0.75))
                                }
                            }
                            .padding(.horizontal, 8)
                            .padding(.vertical, 6)
                            .background(selected ? Color(white: 0.2) : Color(white: 0.1))
                            .overlay(
                                RoundedRectangle(cornerRadius: 12)
                                    .stroke(selected ? Color.green : Color.white.opacity(0.25), lineWidth: selected ? 2 : 1)
                            )
                            .clipShape(RoundedRectangle(cornerRadius: 12))
                            .onTapGesture { viewModel.selectQueuedPhoto(index: idx) }
                        }
                    }
                    .padding(.horizontal, 12)
                    .padding(.bottom, 6)
                }
            }

            CropImageView(
                image: activePhoto.currentImage,
                cropRect: Binding(
                    get: { viewModel.activePhoto?.cropRect ?? .defaultIngredients },
                    set: { viewModel.updateCropRect($0) }
                )
            )
            .padding(.horizontal, 12)

            VStack(spacing: 10) {
                HStack(spacing: 8) {
                    Image(systemName: "info.circle.fill")
                        .foregroundStyle(.tint)
                    Text(viewModel.queuedPhotos.count > 1
                         ? "Crop each photo to its ingredients. Duplicate ingredients across photos will be removed automatically."
                         : "Drag corners/edges to isolate ingredients. Long list? Tap '+ Add Photo' to capture all remaining ingredients.")
                        .font(.caption)
                        .foregroundStyle(.primary)
                }
                .padding(10)
                .frame(maxWidth: .infinity, alignment: .leading)
                .background(Color.accentColor.opacity(0.12))
                .clipShape(RoundedRectangle(cornerRadius: 10))

                HStack(spacing: 8) {
                    Button {
                        viewModel.retakeActivePhoto()
                    } label: {
                        Label("Retake", systemImage: "arrow.clockwise")
                            .font(.caption)
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 10)
                    }
                    .buttonStyle(.bordered)
                    .disabled(viewModel.isAnalyzing)

                    Button {
                        viewModel.applyCropSelection()
                    } label: {
                        Label("Apply Crop", systemImage: "crop")
                            .font(.caption)
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 10)
                    }
                    .buttonStyle(.bordered)
                    .disabled(viewModel.isAnalyzing || activePhoto.cropRect.isFullImage)

                    Button {
                        viewModel.addAnotherPhoto()
                    } label: {
                        Label("+ Add Photo", systemImage: "camera.badge.ellipsis")
                            .font(.caption)
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 10)
                    }
                    .buttonStyle(.bordered)
                    .disabled(viewModel.isAnalyzing)
                }

                Button {
                    viewModel.proceedWithQueuedPhotos()
                } label: {
                    Label(
                        viewModel.queuedPhotos.count > 1
                            ? "Analyze All (\(viewModel.queuedPhotos.count) Photos)"
                            : "Analyze Ingredients",
                        systemImage: "checkmark.circle.fill"
                    )
                    .fontWeight(.bold)
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 12)
                }
                .buttonStyle(.borderedProminent)
                .disabled(viewModel.isAnalyzing)
            }
            .padding(16)
            .background(Color(.systemBackground))
            .clipShape(RoundedRectangle(cornerRadius: 24))
        }
        .background(Color(red: 0x0F / 255, green: 0x17 / 255, blue: 0x2A / 255).ignoresSafeArea())
    }

    private var cameraPermissionView: some View {
        VStack(spacing: 18) {
            Image(systemName: "camera.fill")
                .font(.system(size: 40))
                .foregroundStyle(.tint)
                .frame(width: 84, height: 84)
                .background(Color.accentColor.opacity(0.14))
                .clipShape(Circle())

            Text("Camera Permission Needed")
                .font(.title2)
                .fontWeight(.bold)

            Text("Food Content Scanner uses your camera to photograph ingredient labels on packaged foods, crop them, and analyze every ingredient live.")
                .font(.subheadline)
                .foregroundStyle(.secondary)
                .multilineTextAlignment(.center)

            Button {
                if let url = URL(string: UIApplication.openSettingsURLString) {
                    UIApplication.shared.open(url)
                }
            } label: {
                Text("Open App Settings")
                    .fontWeight(.bold)
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 12)
            }
            .buttonStyle(.borderedProminent)

            PhotosPicker(selection: $selectedPhotoItem, matching: .images) {
                Label("Choose Packet Photo from Photos", systemImage: "photo.on.rectangle")
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 12)
            }
            .buttonStyle(.bordered)

            Button("Try Sample Chips Packet") {
                viewModel.runSampleScan()
            }
            Button("Back to Previous Scans") {
                viewModel.backToHistoryHome()
            }
        }
        .padding(28)
    }

    private var analyzingOverlay: some View {
        ZStack {
            Color.black.opacity(0.72).ignoresSafeArea()
            VStack(spacing: 14) {
                ProgressView()
                    .scaleEffect(1.3)
                Text("Analyzing Food Contents")
                    .font(.headline)
                Text(viewModel.analyzingStep)
                    .font(.caption)
                    .foregroundStyle(.secondary)
                    .multilineTextAlignment(.center)
            }
            .padding(24)
            .frame(maxWidth: 320)
            .background(Color(.systemBackground))
            .clipShape(RoundedRectangle(cornerRadius: 22))
        }
    }
}

// MARK: - AVFoundation Camera Preview Bridge
private struct CameraPreviewRepresentable: UIViewRepresentable {
    @Binding var flashEnabled: Bool
    @Binding var triggerCapture: Bool
    let onCaptured: (UIImage) -> Unit

    func makeCoordinator() -> Coordinator {
        Coordinator(onCaptured: onCaptured)
    }

    func makeUIView(context: Context) -> PreviewUIView {
        let view = PreviewUIView()
        context.coordinator.setupSession(in: view)
        return view
    }

    func updateUIView(_ uiView: PreviewUIView, context: Context) {
        context.coordinator.updateFlash(enabled: flashEnabled)
        if triggerCapture {
            DispatchQueue.main.async {
                triggerCapture = false
                context.coordinator.capturePhoto()
            }
        }
    }

    static func dismantleUIView(_ uiView: PreviewUIView, coordinator: Coordinator) {
        coordinator.stopSession()
    }

    final class PreviewUIView: UIView {
        override class var layerClass: AnyClass { AVCaptureVideoPreviewLayer.self }
        var previewLayer: AVCaptureVideoPreviewLayer { layer as! AVCaptureVideoPreviewLayer }
    }

    final class Coordinator: NSObject, AVCapturePhotoCaptureDelegate {
        private let session = AVCaptureSession()
        private let photoOutput = AVCapturePhotoOutput()
        private let onCaptured: (UIImage) -> Unit

        init(onCaptured: @escaping (UIImage) -> Unit) {
            self.onCaptured = onCaptured
        }

        func setupSession(in view: PreviewUIView) {
            session.beginConfiguration()
            session.sessionPreset = .photo
            if let device = AVCaptureDevice.default(.builtInWideAngleCamera, for: .video, position: .back),
               let input = try? AVCaptureDeviceInput(device: device),
               session.canAddInput(input) {
                session.addInput(input)
            }
            if session.canAddOutput(photoOutput) {
                session.addOutput(photoOutput)
            }
            session.commitConfiguration()

            view.previewLayer.session = session
            view.previewLayer.videoGravity = .resizeAspectFill

            DispatchQueue.global(qos: .userInitiated).async {
                self.session.startRunning()
            }
        }

        func stopSession() {
            DispatchQueue.global(qos: .userInitiated).async {
                if self.session.isRunning {
                    self.session.stopRunning()
                }
            }
        }

        func updateFlash(enabled: Bool) {
            guard let device = AVCaptureDevice.default(for: .video), device.hasTorch else { return }
            try? device.lockForConfiguration()
            device.torchMode = enabled ? .on : .off
            device.unlockForConfiguration()
        }

        func capturePhoto() {
            let settings = AVCapturePhotoSettings()
            photoOutput.capturePhoto(with: settings, delegate: self)
        }

        func photoOutput(_ output: AVCapturePhotoOutput, didFinishProcessingPhoto photo: AVCapturePhoto, error: Error?) {
            guard error == nil,
                  let data = photo.fileDataRepresentation(),
                  let img = UIImage(data: data) else { return }
            DispatchQueue.main.async {
                self.onCaptured(img)
            }
        }
    }
}
