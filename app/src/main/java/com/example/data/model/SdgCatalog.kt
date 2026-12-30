package com.example.data.model

object SdgCatalog {
    val connections: List<SdgConnection> = listOf(
        SdgConnection(
            number = 2,
            title = "Zero Hunger",
            targetCode = "Target 2.1",
            headline = "End hunger and ensure safe, nutritious food access for all.",
            howFoodLoopConnects = "FoodLoop diverts freshly prepared surplus meals from restaurants, hostel messes, caterers, and households straight to registered NGOs and community kitchens while food is still safe and wholesome.",
            actionChecklist = listOf(
                "Publish surplus meals before peak pickup cutoffs",
                "Specify dietary type and exact serving count",
                "Confirm timely collection with local NGOs"
            )
        ),
        SdgConnection(
            number = 12,
            title = "Responsible Consumption & Production",
            targetCode = "Target 12.3",
            headline = "Halve per-capita food waste across retail and consumer kitchens.",
            howFoodLoopConnects = "By tracking every surplus item transparently from Available to Requested to Collected, FoodLoop builds accountability across kitchens and helps donors spot recurring excess patterns.",
            actionChecklist = listOf(
                "Pack edible surplus cleanly in labeled trays",
                "Track weekly rescued servings in the Impact view",
                "Share bakery and produce leftovers same-day"
            )
        ),
        SdgConnection(
            number = 13,
            title = "Climate Action",
            targetCode = "Target 13.3",
            headline = "Cut methane emissions caused by landfill food decomposition.",
            howFoodLoopConnects = "Every kilogram of edible food rescued avoids roughly 2.5 kg of CO2-equivalent emissions from wasted farming inputs and landfill methane. FoodLoop estimates live climate savings for every collected meal.",
            actionChecklist = listOf(
                "Prioritize rapid local pickups to minimize transport",
                "Keep cooked meals covered to preserve freshness",
                "Celebrate avoided CO2e alongside meals shared"
            )
        ),
        SdgConnection(
            number = 17,
            title = "Partnerships for the Goals",
            targetCode = "Target 17.17",
            headline = "Strengthen community partnerships between businesses and NGOs.",
            howFoodLoopConnects = "FoodLoop acts as the lightweight digital bridge uniting hospitality donors, student messes, households, NGOs, and civic administrators around one shared status workflow.",
            actionChecklist = listOf(
                "Register your kitchen or NGO organization profile",
                "Coordinate smooth handoffs using pickup notes",
                "Onboard nearby eateries and shelters into the loop"
            )
        )
    )
}
