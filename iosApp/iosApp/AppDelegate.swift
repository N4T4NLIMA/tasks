import UIKit
import FirebaseCore
import ComposeApp

final class AppDelegate: NSObject, UIApplicationDelegate {
    func application(
        _ application: UIApplication,
        didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]? = nil
    ) -> Bool {
        FirebaseApp.configure()
        CrashlyticsKt.installCrashlytics()
        AnalyticsBridgeKt.installAnalytics(analytics: PostHogBridge())
        AppStoreBridgeKt.installAppStore(store: StoreKitBridge())
        return true
    }
}
