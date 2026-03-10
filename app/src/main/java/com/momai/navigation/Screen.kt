package com.momai.navigation

/**
 * Sealed class representing all navigation destinations in the app
 */
sealed class Screen(val route: String) {

    // Auth screens
    object Login : Screen("login")
    object Register : Screen("register")
    object ForgotPassword : Screen("forgot_password")
    object ResetPassword : Screen("reset_password")

    // Main navigation tabs
    object Home : Screen("home")
    object Appointments : Screen("appointments")
    object Booking : Screen("booking")
    object Providers : Screen("providers")
    object Settings : Screen("settings")

    // Appointment screens
    object AppointmentList : Screen("appointment_list")
    object AppointmentDetail : Screen("appointment_detail/{appointmentId}") {
        fun createRoute(appointmentId: String) = "appointment_detail/$appointmentId"
    }
    object NewAppointment : Screen("new_appointment")
    object EditAppointment : Screen("edit_appointment/{appointmentId}") {
        fun createRoute(appointmentId: String) = "edit_appointment/$appointmentId"
    }

    // Provider screens
    object ProviderList : Screen("provider_list")
    object ProviderDetail : Screen("provider_detail/{providerId}") {
        fun createRoute(providerId: String) = "provider_detail/$providerId"
    }
    object NewProvider : Screen("new_provider")
    object EditProvider : Screen("edit_provider/{providerId}") {
        fun createRoute(providerId: String) = "edit_provider/$providerId"
    }
    object ProviderSearch : Screen("provider_search")

    // AI Booking screens
    object NewAIBooking : Screen("new_ai_booking")
    object BookingList : Screen("booking_list")
    object BookingDetail : Screen("booking_detail/{requestId}") {
        fun createRoute(requestId: String) = "booking_detail/$requestId"
    }
    object MomMe : Screen("mom_me")
    object PendingBookings : Screen("pending_bookings")

    // Category screens
    object CategoryManagement : Screen("category_management")
    object NewCategory : Screen("new_category")
    object EditCategory : Screen("edit_category/{categoryId}") {
        fun createRoute(categoryId: String) = "edit_category/$categoryId"
    }

    // Calendar screens
    object Calendar : Screen("calendar")
    object CalendarSync : Screen("calendar_sync")

    // Settings screens
    object Profile : Screen("profile")
    object AISettings : Screen("ai_settings")
    object BYOKSetup : Screen("byok_setup")
    object TwilioSettings : Screen("twilio_settings")
    object NotificationSettings : Screen("notification_settings")
    object TwoFactorAuth : Screen("two_factor_auth")
    object Subscription : Screen("subscription")
    object Paywall : Screen("paywall/{planId}") {
        fun createRoute(planId: String) = "paywall/$planId"
    }

    // Integration screens
    object GoogleCalendar : Screen("google_calendar")
    object AppleCalendar : Screen("apple_calendar")

    // Medical info screens
    object MedicalInfo : Screen("medical_info")
    object InsuranceInfo : Screen("insurance_info")
    object EmergencyContact : Screen("emergency_contact")

    // Legal & Support screens
    object PrivacyPolicy : Screen("privacy_policy")
    object TermsAndConditions : Screen("terms_and_conditions")
    object ContactUs : Screen("contact_us")
    object About : Screen("about")
    object ChangePassword : Screen("change_password")
    object ExportWallet : Screen("export_wallet")
    object SendFunds : Screen("send_funds")
    object ConnectEmail : Screen("connect_email")

    // Onboarding screens
    object Onboarding : Screen("onboarding")
    object OnboardingWelcome : Screen("onboarding_welcome")
    object OnboardingFeatures : Screen("onboarding_features")
    object OnboardingPermissions : Screen("onboarding_permissions")
}

/**
 * Bottom navigation items
 */
enum class BottomNavItem(
    val route: String,
    val title: String,
    val icon: String
) {
    HOME(
        route = Screen.Home.route,
        title = "Home",
        icon = "home"
    ),
    APPOINTMENTS(
        route = Screen.AppointmentList.route,
        title = "Appointments",
        icon = "calendar_today"
    ),
    BOOKING(
        route = Screen.BookingList.route,
        title = "AI Booking",
        icon = "smart_toy"
    ),
    PROVIDERS(
        route = Screen.ProviderList.route,
        title = "Providers",
        icon = "business"
    ),
    SETTINGS(
        route = Screen.Settings.route,
        title = "Settings",
        icon = "settings"
    )
}

/**
 * Helper function to extract route arguments
 */
fun String.getRouteWithArgs(vararg args: Pair<String, String>): String {
    var route = this
    args.forEach { (key, value) ->
        route = route.replace("{$key}", value)
    }
    return route
}
