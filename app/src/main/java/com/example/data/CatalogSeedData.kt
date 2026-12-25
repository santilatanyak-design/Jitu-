package com.example.data

import com.example.R

object CatalogSeedData {
    const val ADMIN_EMAIL = "nayakjitu986@gmail.com"

    fun coverDrawableForKey(key: String): Int = when (key.lowercase()) {
        "ads" -> R.drawable.img_course_ads_1798220923867
        "email" -> R.drawable.img_course_email_1798220925045
        "hero" -> R.drawable.img_hero_banner_1798220924572
        else -> R.drawable.img_course_seo_1798220923230
    }

    val starterCourses: List<Course> = listOf(
        Course(
            id = "seo_authority_playbook",
            title = "Technical SEO & Authority Playbook",
            subtitle = "Turn organic search into a compounding acquisition channel",
            category = CourseCategory.SEO.name,
            priceUsd = 49.0,
            pageCount = 164L,
            fileSizeMb = 22.4,
            edition = "2026 Edition",
            rating = 4.9,
            description = "A complete PDF field guide covering crawl budgets, programmatic landing pages, internal link clustering, schema markup, and sustainable link-earning systems designed for modern SaaS and ecommerce teams.",
            modules = listOf(
                "01 · Crawl Architecture & Site Taxonomy",
                "02 · High-Intent Keyword Clustering Matrix",
                "03 · On-Page Semantics & Schema Blueprints",
                "04 · Core Web Vitals Optimization Checklist",
                "05 · Editorial Backlink Outreach Templates",
                "06 · 90-Day Organic Traffic Audit Worksheet",
            ),
            coverKey = "seo",
            featured = true,
            published = true,
            authorName = "Jitu Nayak",
            createdByUid = "catalog_seed",
        ),
        Course(
            id = "paid_ads_scaling_guide",
            title = "Paid Ads & Funnel Scaling System",
            subtitle = "Profitable Meta & Google campaigns from $50/day to scale",
            category = CourseCategory.PAID_ADS.name,
            priceUsd = 59.0,
            pageCount = 192L,
            fileSizeMb = 28.6,
            edition = "2026 Edition",
            rating = 4.8,
            description = "Master creative testing sprints, landing page message-match, conversion tracking, and budget pacing rules across Meta Ads and Google Search. Includes swipe templates, ROAS calculators, and kill/scale decision trees.",
            modules = listOf(
                "01 · Unit Economics & Target CAC Formulas",
                "02 · Creative Testing Matrix (Hooks & Angles)",
                "03 · Meta Advantage+ Campaign Structure",
                "04 · High-Converting Search Intent Architecture",
                "05 · Post-Click Landing Page Wireframes",
                "06 · Attribution, Server-Side Tracking & Reporting",
            ),
            coverKey = "ads",
            featured = true,
            published = true,
            authorName = "Jitu Nayak",
            createdByUid = "catalog_seed",
        ),
        Course(
            id = "email_lifecycle_engine",
            title = "Lifecycle Email & Retention Engine",
            subtitle = "Automated flows that convert leads and recover churn",
            category = CourseCategory.EMAIL.name,
            priceUsd = 39.0,
            pageCount = 128L,
            fileSizeMb = 15.2,
            edition = "2026 Edition",
            rating = 4.9,
            description = "Build automated welcome sequences, abandoned cart recovery, post-purchase onboarding, and win-back campaigns. Ships with 40+ copy-ready plain-text and HTML email frameworks plus deliverability checklists.",
            modules = listOf(
                "01 · Inbox Deliverability, SPF, DKIM & DMARC",
                "02 · 5-Part Lead Magnet Welcome Sequence",
                "03 · Abandoned Checkout & Browse Recovery",
                "04 · Segmentation by RFM & Engagement Score",
                "05 · High-Open Subject Line Formula Library",
                "06 · Quarterly List Hygiene & Sunset Flows",
            ),
            coverKey = "email",
            featured = false,
            published = true,
            authorName = "Jitu Nayak",
            createdByUid = "catalog_seed",
        ),
        Course(
            id = "content_growth_manual",
            title = "Content Distribution & Brand Manual",
            subtitle = "Turn one flagship asset into 30 days of demand",
            category = CourseCategory.CONTENT.name,
            priceUsd = 34.0,
            pageCount = 116L,
            fileSizeMb = 19.0,
            edition = "2026 Edition",
            rating = 4.7,
            description = "A pragmatic editorial calendar and repurposing playbook built for solo founders and lean marketing teams. Learn how to write authority-building case studies, LinkedIn carousels, and newsletter essays that drive qualified pipeline.",
            modules = listOf(
                "01 · Positioning & Category Point-of-View",
                "02 · The Pillar-to-Micro Content Flywheel",
                "03 · Editorial Calendar & Production SOPs",
                "04 · Conversion Copywriting for Case Studies",
                "05 · Organic Social Distribution Checklists",
            ),
            coverKey = "hero",
            featured = false,
            published = true,
            authorName = "Jitu Nayak",
            createdByUid = "catalog_seed",
        ),
        Course(
            id = "ga4_revenue_analytics",
            title = "GA4 & Revenue Attribution Handbook",
            subtitle = "Connect every marketing dollar directly to revenue",
            category = CourseCategory.ANALYTICS.name,
            priceUsd = 44.0,
            pageCount = 148L,
            fileSizeMb = 21.3,
            edition = "2026 Edition",
            rating = 4.8,
            description = "Stop guessing which channel actually drives customers. Set up clean UTM taxonomy, event schemas, funnel exploration reports, and executive KPI scorecards that stakeholders trust every Monday morning.",
            modules = listOf(
                "01 · Clean Event Naming & UTM Governance",
                "02 · GA4 Custom Funnels & Cohort Retention",
                "03 · Multi-Touch Attribution Trade-Offs",
                "04 · Weekly Growth Scorecard Templates",
                "05 · Privacy-First Consent & Server Tagging",
            ),
            coverKey = "seo",
            featured = false,
            published = true,
            authorName = "Jitu Nayak",
            createdByUid = "catalog_seed",
        ),
        Course(
            id = "full_stack_marketing_bundle",
            title = "Complete Growth Marketing PDF Bundle",
            subtitle = "All 5 playbooks + swipe files, checklists & spreadsheets",
            category = CourseCategory.PAID_ADS.name,
            priceUsd = 149.0,
            pageCount = 748L,
            fileSizeMb = 106.5,
            edition = "All-Access PDF Pack",
            rating = 5.0,
            description = "Our flagship library combining Technical SEO, Paid Ads Scaling, Email Lifecycle Automation, Content Distribution, and GA4 Revenue Analytics into one cohesive digital marketing reference pack with lifetime 2026 updates.",
            modules = listOf(
                "Included · Technical SEO & Authority Playbook (164 pp)",
                "Included · Paid Ads & Funnel Scaling System (192 pp)",
                "Included · Lifecycle Email & Retention Engine (128 pp)",
                "Included · Content Distribution & Brand Manual (116 pp)",
                "Included · GA4 & Revenue Attribution Handbook (148 pp)",
                "Bonus · 12 Launch Checklists & KPI Frameworks",
            ),
            coverKey = "ads",
            featured = true,
            published = true,
            authorName = "Jitu Nayak",
            createdByUid = "catalog_seed",
        ),
    )

    fun chapterHighlightsFor(course: Course): List<Pair<String, String>> =
        course.modules.mapIndexed { idx, module ->
            module to when (idx % 4) {
                0 -> "Establish repeatable baselines before scaling spend. Audit existing assets, remove structural bottlenecks, and lock measurable success targets tied directly to qualified revenue rather than vanity impressions."
                1 -> "Deploy disciplined sprint experiments with clear hypotheses, pre-defined sample thresholds, and one primary variable per test cycle. Document every winner inside your central team playbook."
                2 -> "Automate handoffs between discovery, lead capture, and nurture sequences so prospective buyers experience consistent messaging from their first click through final purchase confirmation."
                else -> "Review weekly cohort conversion rates, payback windows, and retention curves every Monday. Reallocate budget swiftly toward compounding channels with verified margin expansion."
            }
        }
}
