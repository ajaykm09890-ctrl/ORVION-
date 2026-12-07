package com.example.data

import com.example.data.model.CatalogCategory
import com.example.data.model.CatalogItem
import com.example.data.model.EbookChapter
import com.example.data.model.ItemReview
import com.example.data.model.MiniGameType

object CatalogData {
    const val ADMIN_EMAIL = "manonith22m@gmail.com"

    val starterReviews: Map<String, List<ItemReview>> = mapOf(
        "ebook_systems_shaders" to listOf(
            ItemReview(
                id = "seed_1",
                userId = "seed_1",
                itemId = "ebook_systems_shaders",
                reviewerName = "Karan S.",
                rating = 5L,
                comment = "Crystal-clear explanation of tile-based GPU rendering and cloud encoding."
            )
        ),
        "ebook_monsoon_chronicles" to listOf(
            ItemReview(
                id = "seed_2",
                userId = "seed_2",
                itemId = "ebook_monsoon_chronicles",
                reviewerName = "Meera V.",
                rating = 5L,
                comment = "Loved the rainy neon Kochi atmosphere. Worth every rupee!"
            )
        ),
        "ebook_product_craft" to listOf(
            ItemReview(
                id = "seed_3",
                userId = "seed_3",
                itemId = "ebook_product_craft",
                reviewerName = "Arjun P.",
                rating = 4L,
                comment = "Great free starter guide on mobile ergonomics and dark mode contrast."
            )
        ),
        "app_focus_grid" to listOf(
            ItemReview(
                id = "seed_4",
                userId = "seed_4",
                itemId = "app_focus_grid",
                reviewerName = "Neha R.",
                rating = 5L,
                comment = "Clean dark sprint timer with zero distractions."
            )
        ),
        "game_orbital_breaker" to listOf(
            ItemReview(
                id = "seed_5",
                userId = "seed_5",
                itemId = "game_orbital_breaker",
                reviewerName = "Vikram D.",
                rating = 5L,
                comment = "Super smooth physics and the v1.2.0 patch makes controls even snappier."
            )
        ),
        "game_void_dodge" to listOf(
            ItemReview(
                id = "seed_6",
                userId = "seed_6",
                itemId = "game_void_dodge",
                reviewerName = "Riya M.",
                rating = 5L,
                comment = "Intense arcade action—once bought, I can reinstall anytime without paying again."
            )
        ),
        "cloud_neon_racer" to listOf(
            ItemReview(
                id = "seed_7",
                userId = "seed_7",
                itemId = "cloud_neon_racer",
                reviewerName = "Siddharth K.",
                rating = 5L,
                comment = "A full hour of 60 FPS cloud play for one flat hourly rate is unbeatable!"
            )
        )
    )

    val items: List<CatalogItem> = listOf(
        // --- EBOOKS (Mostly paid, only select editions free) ---
        CatalogItem(
            id = "ebook_systems_shaders",
            title = "Systems & Shaders",
            subtitle = "Aarav Mehta • 240 Pages",
            category = CatalogCategory.EBOOK,
            priceRupees = 25,
            sizeMb = 14,
            rating = 4.9f,
            reviewCount = 1,
            latestVersion = "2.0.0",
            badge = "Paid Ebook",
            description = "A visual deep dive into real-time graphics pipelines, frame pacing, and mobile GPU architecture for modern creators.",
            tags = listOf("Tech", "Graphics", "Engineering"),
            ebookChapters = listOf(
                EbookChapter(
                    title = "Chapter 1: Pixels in Motion",
                    content = "Every frame rendered on a mobile display begins long before light leaves the OLED matrix. Geometry streams through vertex shaders, fragments are shaded in parallel warps, and tile-based renderers keep memory bandwidth low.\n\nUnderstanding tile memory lets you design interfaces and game worlds that stay locked at 120 FPS without thermal throttling."
                ),
                EbookChapter(
                    title = "Chapter 2: Light, Shadow & Bloom",
                    content = "Physically based lighting separates diffuse albedo from metallic reflectance. By combining signed distance fields with soft rim highlights, compact shaders achieve console-grade depth inside a 14 MB digital edition."
                ),
                EbookChapter(
                    title = "Chapter 3: Latency & Cloud Frames",
                    content = "When frames render in a cloud GPU node, encoding latency replaces local fill-rate as the primary budget. Hardware HEVC slices and predictive input sampling keep arcade controls crisp at 60+ FPS."
                )
            )
        ),
        CatalogItem(
            id = "ebook_monsoon_chronicles",
            title = "Monsoon Chronicles",
            subtitle = "Kavya Nair • 312 Pages",
            category = CatalogCategory.EBOOK,
            priceRupees = 20,
            sizeMb = 11,
            rating = 4.8f,
            reviewCount = 1,
            latestVersion = "1.1.0",
            badge = "Paid Ebook",
            description = "An atmospheric sci-fi mystery set in a rain-drenched coastal metropolis where memories are traded as encrypted cassettes.",
            tags = listOf("Sci-Fi", "Mystery", "Novel"),
            ebookChapters = listOf(
                EbookChapter(
                    title = "Chapter 1: Neon Rain over Kochi",
                    content = "The ferry terminal smelled of ozone and roasted cardamom. Maya adjusted her waterproof collar as the holographic departure board flickered through three dialects.\n\nSomewhere inside Locker 48 sat a magnetic spool containing twelve minutes of someone else's summer."
                ),
                EbookChapter(
                    title = "Chapter 2: The Archive Pier",
                    content = "By midnight, the tide had climbed the seawall. Streetlamps reflected emerald trails across the wet asphalt while the sound of distant cargo drones hummed beneath the thunder."
                )
            )
        ),
        CatalogItem(
            id = "ebook_product_craft",
            title = "Zero-Friction Design",
            subtitle = "Rohan Kulkarni • 188 Pages",
            category = CatalogCategory.EBOOK,
            priceRupees = 0,
            sizeMb = 9,
            rating = 4.7f,
            reviewCount = 1,
            latestVersion = "1.0.0",
            badge = "Free Ebook Edition",
            description = "Practical patterns for tactile micro-interactions, dark-mode contrast ratios, and gesture-first mobile ergonomics.",
            tags = listOf("Design", "UX", "Free"),
            ebookChapters = listOf(
                EbookChapter(
                    title = "Chapter 1: Thumb Zones & Rhythm",
                    content = "Great mobile software respects reachability. Placing primary navigation within the natural arc of the thumb reduces fatigue while increasing task completion speed."
                ),
                EbookChapter(
                    title = "Chapter 2: Typography with Contrast",
                    content = "Pairing geometric display faces with humanist body type creates instant hierarchy. Monospace tabular numerals prevent jitter when live timers or wallet balances tick."
                )
            )
        ),
        CatalogItem(
            id = "ebook_indie_founders",
            title = "Indie Studio Playbook",
            subtitle = "Devika Rao • 204 Pages",
            category = CatalogCategory.EBOOK,
            priceRupees = 30,
            sizeMb = 12,
            rating = 4.8f,
            reviewCount = 0,
            latestVersion = "1.4.0",
            badge = "Paid Ebook",
            description = "How small two-person teams ship polished digital stores, fair 1-hour cloud passes, and loyal communities.",
            tags = listOf("Startups", "Gaming", "Strategy"),
            ebookChapters = listOf(
                EbookChapter(
                    title = "Chapter 1: Micro-Pricing That Scales",
                    content = "Affordable hourly passes for a full hour of cloud play remove commitment barriers and invite weekend players to discover deep worlds effortlessly."
                ),
                EbookChapter(
                    title = "Chapter 2: Trust & Transparency",
                    content = "Clear wallet ledgers, instant redemption counts, and zero hidden clutter turn first-time visitors into lifelong regulars."
                )
            )
        ),

        // --- APPS (Mix of Free & Paid) ---
        CatalogItem(
            id = "app_focus_grid",
            title = "FocusGrid Studio",
            subtitle = "ORVION Labs • Productivity",
            category = CatalogCategory.APP,
            priceRupees = 0,
            sizeMb = 28,
            rating = 4.9f,
            reviewCount = 1,
            latestVersion = "2.1.0",
            badge = "Free App",
            description = "Minimalist deep-work sprint timer, Pomodoro cadence tracker, and distraction blocker built for creators and students.",
            tags = listOf("Productivity", "Timer", "Free"),
            appHighlights = listOf(
                "25 / 50-minute deep focus sprint intervals",
                "Ambient dark cockpit UI with zero distractions",
                "Instant session streak summary"
            )
        ),
        CatalogItem(
            id = "app_chroma_deck",
            title = "ChromaDeck Palette",
            subtitle = "PixelForge Studio • Design",
            category = CatalogCategory.APP,
            priceRupees = 15,
            sizeMb = 34,
            rating = 4.7f,
            reviewCount = 0,
            latestVersion = "1.5.0",
            badge = "Paid App",
            description = "Generate accessible Material 3 color harmonies, inspect contrast ratios, and export hex tokens on the go.",
            tags = listOf("Design", "Colors", "Pro"),
            appHighlights = listOf(
                "WCAG AA/AAA contrast checker",
                "Dark & light surface token preview",
                "One-tap hex swatch copying"
            )
        ),
        CatalogItem(
            id = "app_sonic_synth",
            title = "PulseWave Synth",
            subtitle = "AudioVibe • Music",
            category = CatalogCategory.APP,
            priceRupees = 25,
            sizeMb = 56,
            rating = 4.8f,
            reviewCount = 0,
            latestVersion = "3.0.1",
            badge = "Paid App",
            description = "Pocket lo-fi beat pad and synth workstation with crisp step sequencers and warm analog presets.",
            tags = listOf("Music", "Audio", "Synth"),
            appHighlights = listOf(
                "16-step lo-fi & synthwave pattern grid",
                "Built-in BPM tap tempo & filter sweep",
                "Headphone-tuned stereo limiter"
            )
        ),
        CatalogItem(
            id = "app_fin_ledger",
            title = "RupeeFlow Budget",
            subtitle = "Veda Soft • Finance",
            category = CatalogCategory.APP,
            priceRupees = 0,
            sizeMb = 22,
            rating = 4.6f,
            reviewCount = 0,
            latestVersion = "1.2.0",
            badge = "Free App",
            description = "Fast daily expense tracker tailored for INR budgets, UPI splits, and monthly savings milestones.",
            tags = listOf("Finance", "INR", "Free"),
            appHighlights = listOf(
                "Instant INR quick-entry keypad",
                "Category breakdown for snacks, travel & gaming",
                "Zero-clutter monthly summary"
            )
        ),

        // --- DOWNLOADABLE GAMES (Free & Paid, with live Update Available detection) ---
        CatalogItem(
            id = "game_orbital_breaker",
            title = "Orbital Breaker DX",
            subtitle = "Starlight Arcade • Arcade",
            category = CatalogCategory.GAME,
            priceRupees = 0,
            sizeMb = 145,
            rating = 4.9f,
            reviewCount = 1,
            latestVersion = "1.2.0",
            initialInstallVersion = "1.0.0",
            updateNotes = "v1.2.0 Update: Smoother paddle physics & neon shield combos",
            badge = "Free Game • Update v1.2.0",
            description = "Smash neon energy shields across 40 cosmic sectors with magnetic paddle boosts and chain combos.",
            tags = listOf("Arcade", "Retro", "Free"),
            cloudSupported = true,
            cloudCostPerHourRupees = 10,
            miniGameType = MiniGameType.ORBITAL_BREAKER
        ),
        CatalogItem(
            id = "game_void_dodge",
            title = "Void Dodge Arena",
            subtitle = "Nebula Interactive • Action",
            category = CatalogCategory.GAME,
            priceRupees = 15,
            sizeMb = 210,
            rating = 4.8f,
            reviewCount = 1,
            latestVersion = "1.3.0",
            initialInstallVersion = "1.0.0",
            updateNotes = "v1.3.0 Update: Added 120Hz frame pacing & new plasma skins",
            badge = "Paid Game",
            description = "Pilot an agile plasma orb through shifting laser barriers and collect emerald energy cores for high multipliers.",
            tags = listOf("Action", "Reflex", "Sci-Fi"),
            cloudSupported = true,
            cloudCostPerHourRupees = 10,
            miniGameType = MiniGameType.VOID_DODGE
        ),
        CatalogItem(
            id = "game_quantum_tap",
            title = "Quantum Striker",
            subtitle = "VoltWorks • Strategy",
            category = CatalogCategory.GAME,
            priceRupees = 0,
            sizeMb = 98,
            rating = 4.7f,
            reviewCount = 0,
            latestVersion = "2.0.0",
            initialInstallVersion = "2.0.0",
            badge = "Free Game",
            description = "Precision target-lock reflex arena where rapid emerald nodes award combo streaks before the timer drops.",
            tags = listOf("Reflex", "Targets", "Free"),
            cloudSupported = true,
            cloudCostPerHourRupees = 10,
            miniGameType = MiniGameType.QUANTUM_TAP
        ),

        // --- CLOUD GAMES (1 Hour Pass) ---
        CatalogItem(
            id = "cloud_neon_racer",
            title = "Neon Cyber Racer",
            subtitle = "Apex Cloud Studios • Racing",
            category = CatalogCategory.CLOUD,
            priceRupees = 0,
            sizeMb = 4800,
            rating = 4.9f,
            reviewCount = 1,
            latestVersion = "3.4.0",
            badge = "1 Hour • Cloud",
            description = "Stream console-grade cyberpunk highway racing instantly at 60 FPS with zero 4.8 GB download wait. Unlocks a full 1-hour pass.",
            tags = listOf("Racing", "Cloud", "Cyberpunk"),
            cloudSupported = true,
            cloudCostPerHourRupees = 10,
            miniGameType = MiniGameType.NEON_RACER
        ),
        CatalogItem(
            id = "cloud_astral_drift",
            title = "Astral Void Drift",
            subtitle = "HyperStream Interactive • Action",
            category = CatalogCategory.CLOUD,
            priceRupees = 0,
            sizeMb = 6200,
            rating = 4.8f,
            reviewCount = 0,
            latestVersion = "2.1.0",
            badge = "1 Hour • Cloud",
            description = "Zero-install cloud survival arena! Dodge incoming meteor corridors in real time on low-latency ORVION cloud nodes.",
            tags = listOf("Action", "Survival", "Cloud"),
            cloudSupported = true,
            cloudCostPerHourRupees = 10,
            miniGameType = MiniGameType.VOID_DODGE
        ),
        CatalogItem(
            id = "cloud_prism_shatter",
            title = "Prism Shatter Ultra",
            subtitle = "Kinetix Cloud • Arcade",
            category = CatalogCategory.CLOUD,
            priceRupees = 0,
            sizeMb = 3100,
            rating = 4.9f,
            reviewCount = 0,
            latestVersion = "1.8.0",
            badge = "1 Hour • Cloud",
            description = "Ray-traced arcade brick-breaker streamed directly to your phone. Play a full 60-minute session per pass.",
            tags = listOf("Arcade", "Raytraced", "Cloud"),
            cloudSupported = true,
            cloudCostPerHourRupees = 10,
            miniGameType = MiniGameType.ORBITAL_BREAKER
        ),
        CatalogItem(
            id = "cloud_hyper_pulse",
            title = "HyperPulse Blitz",
            subtitle = "Nova Cloud • Reflex",
            category = CatalogCategory.CLOUD,
            priceRupees = 0,
            sizeMb = 5400,
            rating = 4.7f,
            reviewCount = 0,
            latestVersion = "1.5.0",
            badge = "1 Hour • Cloud",
            description = "High-speed tactical reflex shooter streamed over ORVION Edge Servers with 1-hour pass sessions.",
            tags = listOf("Shooter", "Esports", "Cloud"),
            cloudSupported = true,
            cloudCostPerHourRupees = 10,
            miniGameType = MiniGameType.QUANTUM_TAP
        )
    )
}
