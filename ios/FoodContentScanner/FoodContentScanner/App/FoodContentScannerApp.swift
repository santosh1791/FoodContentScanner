import SwiftUI

@main
struct FoodContentScannerApp: App {
    @StateObject private var viewModel = ScannerViewModel()

    var body: some Scene {
        WindowGroup {
            ContentRootView(viewModel: viewModel)
        }
    }
}

struct ContentRootView: View {
    @ObservedObject var viewModel: ScannerViewModel

    var body: some View {
        Group {
            switch viewModel.destination {
            case .historyHome:
                HistoryHomeView(viewModel: viewModel)
            case .cameraScan:
                CameraScanView(viewModel: viewModel)
            case .results:
                if let result = viewModel.scanResult {
                    ResultsView(viewModel: viewModel, scanResult: result)
                } else {
                    HistoryHomeView(viewModel: viewModel)
                }
            }
        }
        .animation(.easeInOut(duration: 0.2), value: viewModel.destination)
    }
}
