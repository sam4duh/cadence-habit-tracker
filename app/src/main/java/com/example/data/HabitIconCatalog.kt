package com.example.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsBike
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.automirrored.rounded.EventNote
import androidx.compose.material.icons.automirrored.rounded.ListAlt
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.*
import androidx.compose.ui.graphics.vector.ImageVector

data class HabitIconDef(
    val key: String,
    val label: String,
    val category: String,
    val vector: ImageVector
)

object HabitIconCatalog {
    val categories: List<String> = listOf(
        "All",
        "Fitness",
        "Wellness",
        "Mind",
        "Work",
        "Nutrition",
        "Home",
        "Creative",
        "Finance"
    )

    val icons: List<HabitIconDef> = listOf(
        // Fitness (30)
        HabitIconDef("directions_run", "Run", "Fitness", Icons.AutoMirrored.Rounded.DirectionsRun),
        HabitIconDef("directions_walk", "Walk", "Fitness", Icons.AutoMirrored.Rounded.DirectionsWalk),
        HabitIconDef("directions_bike", "Cycle", "Fitness", Icons.AutoMirrored.Rounded.DirectionsBike),
        HabitIconDef("fitness_center", "Weights", "Fitness", Icons.Rounded.FitnessCenter),
        HabitIconDef("sports_gymnastics", "Gymnastics", "Fitness", Icons.Rounded.SportsGymnastics),
        HabitIconDef("pool", "Swim", "Fitness", Icons.Rounded.Pool),
        HabitIconDef("hiking", "Hike", "Fitness", Icons.Rounded.Hiking),
        HabitIconDef("sports_tennis", "Tennis", "Fitness", Icons.Rounded.SportsTennis),
        HabitIconDef("sports_basketball", "Basketball", "Fitness", Icons.Rounded.SportsBasketball),
        HabitIconDef("sports_soccer", "Soccer", "Fitness", Icons.Rounded.SportsSoccer),
        HabitIconDef("sports_baseball", "Baseball", "Fitness", Icons.Rounded.SportsBaseball),
        HabitIconDef("sports_golf", "Golf", "Fitness", Icons.Rounded.SportsGolf),
        HabitIconDef("sports_volleyball", "Volleyball", "Fitness", Icons.Rounded.SportsVolleyball),
        HabitIconDef("sports_martial_arts", "Martial Arts", "Fitness", Icons.Rounded.SportsMartialArts),
        HabitIconDef("downhill_skiing", "Skiing", "Fitness", Icons.Rounded.DownhillSkiing),
        HabitIconDef("ice_skating", "Skating", "Fitness", Icons.Rounded.IceSkating),
        HabitIconDef("kayaking", "Kayak", "Fitness", Icons.Rounded.Kayaking),
        HabitIconDef("rowing", "Rowing", "Fitness", Icons.Rounded.Rowing),
        HabitIconDef("surfing", "Surfing", "Fitness", Icons.Rounded.Surfing),
        HabitIconDef("skateboarding", "Skate", "Fitness", Icons.Rounded.Skateboarding),
        HabitIconDef("snowboarding", "Snowboard", "Fitness", Icons.Rounded.Snowboarding),
        HabitIconDef("nordic_walking", "Nordic Walk", "Fitness", Icons.Rounded.NordicWalking),
        HabitIconDef("kitesurfing", "Kitesurf", "Fitness", Icons.Rounded.Kitesurfing),
        HabitIconDef("paragliding", "Outdoor Air", "Fitness", Icons.Rounded.Paragliding),
        HabitIconDef("scuba_diving", "Dive", "Fitness", Icons.Rounded.ScubaDiving),
        HabitIconDef("sports_handball", "Handball", "Fitness", Icons.Rounded.SportsHandball),
        HabitIconDef("sports_cricket", "Cricket", "Fitness", Icons.Rounded.SportsCricket),
        HabitIconDef("sports_rugby", "Rugby", "Fitness", Icons.Rounded.SportsRugby),
        HabitIconDef("scoreboard", "Scoreboard", "Fitness", Icons.Rounded.Scoreboard),
        HabitIconDef("timer", "Interval", "Fitness", Icons.Rounded.Timer),

        // Wellness & Health (28)
        HabitIconDef("self_improvement", "Meditate", "Wellness", Icons.Rounded.SelfImprovement),
        HabitIconDef("bedtime", "Sleep", "Wellness", Icons.Rounded.Bedtime),
        HabitIconDef("wb_sunny", "Sunlight", "Wellness", Icons.Rounded.WbSunny),
        HabitIconDef("wb_twilight", "Dawn", "Wellness", Icons.Rounded.WbTwilight),
        HabitIconDef("nights_stay", "Wind Down", "Wellness", Icons.Rounded.NightsStay),
        HabitIconDef("spa", "Spa", "Wellness", Icons.Rounded.Spa),
        HabitIconDef("favorite", "Heart", "Wellness", Icons.Rounded.Favorite),
        HabitIconDef("monitor_heart", "Cardio", "Wellness", Icons.Rounded.MonitorHeart),
        HabitIconDef("air", "Breathwork", "Wellness", Icons.Rounded.Air),
        HabitIconDef("medication", "Vitamins", "Wellness", Icons.Rounded.Medication),
        HabitIconDef("healing", "Recovery", "Wellness", Icons.Rounded.Healing),
        HabitIconDef("vaccines", "Health Shot", "Wellness", Icons.Rounded.Vaccines),
        HabitIconDef("clean_hands", "Hygiene", "Wellness", Icons.Rounded.CleanHands),
        HabitIconDef("sanitizer", "Skincare", "Wellness", Icons.Rounded.Sanitizer),
        HabitIconDef("shower", "Cold Shower", "Wellness", Icons.Rounded.Shower),
        HabitIconDef("bathtub", "Bath", "Wellness", Icons.Rounded.Bathtub),
        HabitIconDef("hot_tub", "Sauna", "Wellness", Icons.Rounded.HotTub),
        HabitIconDef("visibility", "Eye Rest", "Wellness", Icons.Rounded.Visibility),
        HabitIconDef("hearing", "Listen", "Wellness", Icons.Rounded.Hearing),
        HabitIconDef("accessibility_new", "Posture", "Wellness", Icons.Rounded.AccessibilityNew),
        HabitIconDef("balance", "Balance", "Wellness", Icons.Rounded.Balance),
        HabitIconDef("mood", "Mood", "Wellness", Icons.Rounded.Mood),
        HabitIconDef("sentiment_satisfied", "Calm", "Wellness", Icons.Rounded.SentimentSatisfied),
        HabitIconDef("bloodtype", "Checkup", "Wellness", Icons.Rounded.Bloodtype),
        HabitIconDef("thermostat", "Temperature", "Wellness", Icons.Rounded.Thermostat),
        HabitIconDef("monitor_weight", "Weigh In", "Wellness", Icons.Rounded.MonitorWeight),
        HabitIconDef("smoke_free", "Smoke Free", "Wellness", Icons.Rounded.SmokeFree),
        HabitIconDef("no_drinks", "Alcohol Free", "Wellness", Icons.Rounded.NoDrinks),

        // Mind & Learning (28)
        HabitIconDef("menu_book", "Reading", "Mind", Icons.AutoMirrored.Rounded.MenuBook),
        HabitIconDef("auto_stories", "Journal", "Mind", Icons.Rounded.AutoStories),
        HabitIconDef("psychology", "Mindset", "Mind", Icons.Rounded.Psychology),
        HabitIconDef("lightbulb", "Ideas", "Mind", Icons.Rounded.Lightbulb),
        HabitIconDef("school", "Study", "Mind", Icons.Rounded.School),
        HabitIconDef("translate", "Language", "Mind", Icons.Rounded.Translate),
        HabitIconDef("edit_note", "Notes", "Mind", Icons.Rounded.EditNote),
        HabitIconDef("history_edu", "Writing", "Mind", Icons.Rounded.HistoryEdu),
        HabitIconDef("science", "Science", "Mind", Icons.Rounded.Science),
        HabitIconDef("biotech", "Research", "Mind", Icons.Rounded.Biotech),
        HabitIconDef("calculate", "Math", "Mind", Icons.Rounded.Calculate),
        HabitIconDef("extension", "Puzzle", "Mind", Icons.Rounded.Extension),
        HabitIconDef("casino", "Chess/Logic", "Mind", Icons.Rounded.Casino),
        HabitIconDef("memory", "Memory", "Mind", Icons.Rounded.Memory),
        HabitIconDef("podcasts", "Podcast", "Mind", Icons.Rounded.Podcasts),
        HabitIconDef("headphones", "Audiobook", "Mind", Icons.Rounded.Headphones),
        HabitIconDef("library_books", "Library", "Mind", Icons.Rounded.LibraryBooks),
        HabitIconDef("bookmark", "Bookmark", "Mind", Icons.Rounded.Bookmark),
        HabitIconDef("article", "Article", "Mind", Icons.Rounded.Article),
        HabitIconDef("newspaper", "News", "Mind", Icons.Rounded.Newspaper),
        HabitIconDef("quiz", "Flashcards", "Mind", Icons.Rounded.Quiz),
        HabitIconDef("menu", "Review", "Mind", Icons.Rounded.Menu),
        HabitIconDef("center_focus_strong", "Deep Focus", "Mind", Icons.Rounded.CenterFocusStrong),
        HabitIconDef("do_not_disturb_on", "Digital Detox", "Mind", Icons.Rounded.DoNotDisturbOn),
        HabitIconDef("phonelink_off", "No Phone", "Mind", Icons.Rounded.PhonelinkOff),
        HabitIconDef("hourglass_top", "Mindful Pause", "Mind", Icons.Rounded.HourglassTop),
        HabitIconDef("explore", "Curiosity", "Mind", Icons.Rounded.Explore),
        HabitIconDef("public", "World", "Mind", Icons.Rounded.Public),

        // Work & Productivity (28)
        HabitIconDef("check_circle", "Complete", "Work", Icons.Rounded.CheckCircle),
        HabitIconDef("task_alt", "Task", "Work", Icons.Rounded.TaskAlt),
        HabitIconDef("work", "Work", "Work", Icons.Rounded.Work),
        HabitIconDef("code", "Coding", "Work", Icons.Rounded.Code),
        HabitIconDef("terminal", "Terminal", "Work", Icons.Rounded.Terminal),
        HabitIconDef("laptop_mac", "Deep Work", "Work", Icons.Rounded.LaptopMac),
        HabitIconDef("schedule", "Schedule", "Work", Icons.Rounded.Schedule),
        HabitIconDef("alarm", "Wake Early", "Work", Icons.Rounded.Alarm),
        HabitIconDef("event_note", "Plan Day", "Work", Icons.AutoMirrored.Rounded.EventNote),
        HabitIconDef("calendar_today", "Calendar", "Work", Icons.Rounded.CalendarToday),
        HabitIconDef("list_alt", "Checklist", "Work", Icons.AutoMirrored.Rounded.ListAlt),
        HabitIconDef("trending_up", "Progress", "Work", Icons.AutoMirrored.Rounded.TrendingUp),
        HabitIconDef("insights", "Review Metrics", "Work", Icons.Rounded.Insights),
        HabitIconDef("bolt", "Sprint", "Work", Icons.Rounded.Bolt),
        HabitIconDef("flag", "Milestone", "Work", Icons.Rounded.Flag),
        HabitIconDef("rocket_launch", "Ship", "Work", Icons.Rounded.RocketLaunch),
        HabitIconDef("build", "Build", "Work", Icons.Rounded.Build),
        HabitIconDef("design_services", "Design", "Work", Icons.Rounded.DesignServices),
        HabitIconDef("folder", "Organize", "Work", Icons.Rounded.Folder),
        HabitIconDef("inbox", "Inbox Zero", "Work", Icons.Rounded.Inbox),
        HabitIconDef("mail", "Email", "Work", Icons.Rounded.Mail),
        HabitIconDef("call", "Outreach", "Work", Icons.Rounded.Call),
        HabitIconDef("groups", "Team Sync", "Work", Icons.Rounded.Groups),
        HabitIconDef("present_to_all", "Present", "Work", Icons.Rounded.PresentToAll),
        HabitIconDef("record_voice_over", "Practice Talk", "Work", Icons.Rounded.RecordVoiceOver),
        HabitIconDef("mic", "Voice Note", "Work", Icons.Rounded.Mic),
        HabitIconDef("speed", "Efficiency", "Work", Icons.Rounded.Speed),
        HabitIconDef("verified", "Quality", "Work", Icons.Rounded.Verified),

        // Nutrition & Hydration (26)
        HabitIconDef("water_drop", "Hydrate", "Nutrition", Icons.Rounded.WaterDrop),
        HabitIconDef("local_drink", "Water Glass", "Nutrition", Icons.Rounded.LocalDrink),
        HabitIconDef("restaurant", "Home Meal", "Nutrition", Icons.Rounded.Restaurant),
        HabitIconDef("ramen_dining", "Warm Meal", "Nutrition", Icons.Rounded.RamenDining),
        HabitIconDef("rice_bowl", "Grain Bowl", "Nutrition", Icons.Rounded.RiceBowl),
        HabitIconDef("egg_alt", "Protein", "Nutrition", Icons.Rounded.EggAlt),
        HabitIconDef("eco", "Plant Food", "Nutrition", Icons.Rounded.Eco),
        HabitIconDef("park", "Greens", "Nutrition", Icons.Rounded.Park),
        HabitIconDef("local_cafe", "Coffee Limit", "Nutrition", Icons.Rounded.LocalCafe),
        HabitIconDef("emoji_food_beverage", "Tea", "Nutrition", Icons.Rounded.EmojiFoodBeverage),
        HabitIconDef("blender", "Smoothie", "Nutrition", Icons.Rounded.Blender),
        HabitIconDef("kitchen", "Meal Prep", "Nutrition", Icons.Rounded.Kitchen),
        HabitIconDef("soup_kitchen", "Cook", "Nutrition", Icons.Rounded.SoupKitchen),
        HabitIconDef("bakery_dining", "Baking", "Nutrition", Icons.Rounded.BakeryDining),
        HabitIconDef("breakfast_dining", "Breakfast", "Nutrition", Icons.Rounded.BreakfastDining),
        HabitIconDef("lunch_dining", "Lunch", "Nutrition", Icons.Rounded.LunchDining),
        HabitIconDef("dinner_dining", "Dinner", "Nutrition", Icons.Rounded.DinnerDining),
        HabitIconDef("icecream", "No Sugar", "Nutrition", Icons.Rounded.Icecream),
        HabitIconDef("fastfood", "No Junk", "Nutrition", Icons.Rounded.Fastfood),
        HabitIconDef("cookie", "Snack Limit", "Nutrition", Icons.Rounded.Cookie),
        HabitIconDef("local_grocery_store", "Groceries", "Nutrition", Icons.Rounded.LocalGroceryStore),
        HabitIconDef("scale", "Portions", "Nutrition", Icons.Rounded.Scale),
        HabitIconDef("local_fire_department", "Calories", "Nutrition", Icons.Rounded.LocalFireDepartment),
        HabitIconDef("wine_bar", "Zero Wine", "Nutrition", Icons.Rounded.WineBar),
        HabitIconDef("coffee", "Espresso", "Nutrition", Icons.Rounded.Coffee),
        HabitIconDef("tapas", "Light Meal", "Nutrition", Icons.Rounded.Tapas),

        // Home, Family & Care (26)
        HabitIconDef("home", "Home", "Home", Icons.Rounded.Home),
        HabitIconDef("cleaning_services", "Clean", "Home", Icons.Rounded.CleaningServices),
        HabitIconDef("bed", "Make Bed", "Home", Icons.Rounded.Bed),
        HabitIconDef("local_laundry_service", "Laundry", "Home", Icons.Rounded.LocalLaundryService),
        HabitIconDef("dry_cleaning", "Wardrobe", "Home", Icons.Rounded.DryCleaning),
        HabitIconDef("iron", "Ironing", "Home", Icons.Rounded.Iron),
        HabitIconDef("yard", "Garden", "Home", Icons.Rounded.Yard),
        HabitIconDef("grass", "Lawn", "Home", Icons.Rounded.Grass),
        HabitIconDef("local_florist", "Plants", "Home", Icons.Rounded.LocalFlorist),
        HabitIconDef("pets", "Pet Care", "Home", Icons.Rounded.Pets),
        HabitIconDef("child_care", "Family", "Home", Icons.Rounded.ChildCare),
        HabitIconDef("volunteer_activism", "Kindness", "Home", Icons.Rounded.VolunteerActivism),
        HabitIconDef("handshake", "Connect", "Home", Icons.Rounded.Handshake),
        HabitIconDef("forum", "Call Loved", "Home", Icons.Rounded.Forum),
        HabitIconDef("favorite_border", "Gratitude", "Home", Icons.Rounded.FavoriteBorder),
        HabitIconDef("recycling", "Recycle", "Home", Icons.Rounded.Recycling),
        HabitIconDef("compost", "Compost", "Home", Icons.Rounded.Compost),
        HabitIconDef("delete_sweep", "Declutter", "Home", Icons.Rounded.DeleteSweep),
        HabitIconDef("inventory_2", "Tidy Box", "Home", Icons.Rounded.Inventory2),
        HabitIconDef("chair", "Living Room", "Home", Icons.Rounded.Chair),
        HabitIconDef("desk", "Tidy Desk", "Home", Icons.Rounded.Desk),
        HabitIconDef("light", "Lights Out", "Home", Icons.Rounded.Light),
        HabitIconDef("lock", "Lock Up", "Home", Icons.Rounded.Lock),
        HabitIconDef("directions_car", "Car Care", "Home", Icons.Rounded.DirectionsCar),
        HabitIconDef("shopping_bag", "Errands", "Home", Icons.Rounded.ShoppingBag),
        HabitIconDef("weekend", "Rest Day", "Home", Icons.Rounded.Weekend),

        // Creative & Craft (26)
        HabitIconDef("brush", "Paint", "Creative", Icons.Rounded.Brush),
        HabitIconDef("palette", "Color", "Creative", Icons.Rounded.Palette),
        HabitIconDef("draw", "Sketch", "Creative", Icons.Rounded.Draw),
        HabitIconDef("edit", "Draft", "Creative", Icons.Rounded.Edit),
        HabitIconDef("camera_alt", "Photo", "Creative", Icons.Rounded.CameraAlt),
        HabitIconDef("photo_camera", "Capture", "Creative", Icons.Rounded.PhotoCamera),
        HabitIconDef("videocam", "Video", "Creative", Icons.Rounded.Videocam),
        HabitIconDef("movie", "Film", "Creative", Icons.Rounded.Movie),
        HabitIconDef("music_note", "Music", "Creative", Icons.Rounded.MusicNote),
        HabitIconDef("piano", "Piano", "Creative", Icons.Rounded.Piano),
        HabitIconDef("graphic_eq", "Audio Mix", "Creative", Icons.Rounded.GraphicEq),
        HabitIconDef("queue_music", "Practice", "Creative", Icons.Rounded.QueueMusic),
        HabitIconDef("theater_comedy", "Drama", "Creative", Icons.Rounded.TheaterComedy),
        HabitIconDef("architecture", "Drafting", "Creative", Icons.Rounded.Architecture),
        HabitIconDef("carpenter", "Woodwork", "Creative", Icons.Rounded.Carpenter),
        HabitIconDef("handyman", "Craft", "Creative", Icons.Rounded.Handyman),
        HabitIconDef("style", "Curate", "Creative", Icons.Rounded.Style),
        HabitIconDef("auto_awesome", "Create", "Creative", Icons.Rounded.AutoAwesome),
        HabitIconDef("diamond", "Refine", "Creative", Icons.Rounded.Diamond),
        HabitIconDef("filter_vintage", "Botanical", "Creative", Icons.Rounded.FilterVintage),
        HabitIconDef("gesture", "Calligraphy", "Creative", Icons.Rounded.Gesture),
        HabitIconDef("crop", "Edit Frame", "Creative", Icons.Rounded.Crop),
        HabitIconDef("tune", "Fine Tune", "Creative", Icons.Rounded.Tune),
        HabitIconDef("grid_view", "Layout", "Creative", Icons.Rounded.GridView),
        HabitIconDef("layers", "Layers", "Creative", Icons.Rounded.Layers),
        HabitIconDef("format_quote", "Quotes", "Creative", Icons.Rounded.FormatQuote),

        // Finance, Travel & Goals (24)
        HabitIconDef("savings", "Save Money", "Finance", Icons.Rounded.Savings),
        HabitIconDef("account_balance", "Bank", "Finance", Icons.Rounded.AccountBalance),
        HabitIconDef("account_balance_wallet", "Budget", "Finance", Icons.Rounded.AccountBalanceWallet),
        HabitIconDef("payments", "No Spend", "Finance", Icons.Rounded.Payments),
        HabitIconDef("receipt_long", "Log Expense", "Finance", Icons.Rounded.ReceiptLong),
        HabitIconDef("attach_money", "Finance", "Finance", Icons.Rounded.AttachMoney),
        HabitIconDef("pie_chart", "Portfolio", "Finance", Icons.Rounded.PieChart),
        HabitIconDef("bar_chart", "Metrics", "Finance", Icons.Rounded.BarChart),
        HabitIconDef("show_chart", "Growth", "Finance", Icons.Rounded.ShowChart),
        HabitIconDef("credit_card_off", "Zero Impulse", "Finance", Icons.Rounded.CreditCardOff),
        HabitIconDef("shield", "Emergency", "Finance", Icons.Rounded.Shield),
        HabitIconDef("workspace_premium", "Achievement", "Finance", Icons.Rounded.WorkspacePremium),
        HabitIconDef("star", "Priority", "Finance", Icons.Rounded.Star),
        HabitIconDef("military_tech", "Streak Goal", "Finance", Icons.Rounded.MilitaryTech),
        HabitIconDef("emoji_events", "Trophy", "Finance", Icons.Rounded.EmojiEvents),
        HabitIconDef("flight", "Travel Prep", "Finance", Icons.Rounded.Flight),
        HabitIconDef("luggage", "Pack", "Finance", Icons.Rounded.Luggage),
        HabitIconDef("map", "Route", "Finance", Icons.Rounded.Map),
        HabitIconDef("compass_calibration", "Direction", "Finance", Icons.Rounded.CompassCalibration),
        HabitIconDef("anchor", "Anchor", "Finance", Icons.Rounded.Anchor),
        HabitIconDef("terrain", "Summit", "Finance", Icons.Rounded.Terrain),
        HabitIconDef("waves", "Flow", "Finance", Icons.Rounded.Waves),
        HabitIconDef("forest", "Nature", "Finance", Icons.Rounded.Forest),
        HabitIconDef("key", "Key Habit", "Finance", Icons.Rounded.Key)
    )

    private val byKey: Map<String, HabitIconDef> = icons.associateBy { it.key }

    fun resolve(key: String): ImageVector = byKey[key]?.vector ?: Icons.Rounded.CheckCircle

    fun labelFor(key: String): String = byKey[key]?.label ?: "Habit"

    fun filter(query: String, category: String): List<HabitIconDef> {
        val q = query.trim().lowercase()
        return icons.filter { item ->
            val catMatch = category == "All" || item.category.equals(category, ignoreCase = true)
            val qMatch = q.isEmpty() ||
                item.label.lowercase().contains(q) ||
                item.key.lowercase().contains(q) ||
                item.category.lowercase().contains(q)
            catMatch && qMatch
        }
    }
}
