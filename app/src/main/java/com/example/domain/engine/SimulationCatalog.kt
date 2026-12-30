package com.example.domain.engine

import com.example.domain.model.AssetCategory
import com.example.domain.model.AssetItem
import com.example.domain.model.CareerInfo
import com.example.domain.model.CountryProfile
import com.example.domain.model.EducationLevel

object SimulationCatalog {
    private const val BASE_COL_JPY = 1_000_000.0

    private fun colFor(fxPercent: Double, colMult: Double): Double =
        BASE_COL_JPY * colMult * (100.0 / fxPercent)

    val countries = listOf(
        CountryProfile("JP", "Japan", "¥", 0.20, colFor(100.0, 1.00), 92, fxPercent = 100.0, salaryMult = 1.00, colMult = 1.00),
        CountryProfile("US", "United States", "$", 0.22, colFor(16200.0, 1.39), 76, fxPercent = 16200.0, salaryMult = 1.72, colMult = 1.39),
        CountryProfile("GB", "United Kingdom", "£", 0.24, colFor(20600.0, 1.32), 86, fxPercent = 20600.0, salaryMult = 1.34, colMult = 1.32),
        CountryProfile("DE", "Germany", "€", 0.25, colFor(17300.0, 1.25), 89, fxPercent = 17300.0, salaryMult = 1.38, colMult = 1.25),
        CountryProfile("FR", "France", "€", 0.26, colFor(17300.0, 1.28), 90, fxPercent = 17300.0, salaryMult = 1.28, colMult = 1.28),
        CountryProfile("SG", "Singapore", "S$", 0.14, colFor(12400.0, 1.74), 94, fxPercent = 12400.0, salaryMult = 1.64, colMult = 1.74),
        CountryProfile("BR", "Brazil", "R$", 0.18, colFor(2800.0, 0.63), 74, fxPercent = 2800.0, salaryMult = 0.38, colMult = 0.63),
        CountryProfile("ID", "Indonesia", "Rp", 0.15, colFor(0.9, 0.49), 72, fxPercent = 0.9, salaryMult = 0.24, colMult = 0.49)
    )

    val firstNamesFemale = listOf(
        "Claire", "Sora", "Elena", "Nadia", "Maya", "Chloe", "Ayu", "Camille", "Hana", "Zoe", "Sofia", "Iris"
    )
    val firstNamesMale = listOf(
        "Lucas", "Kenji", "Julian", "Tariq", "Mateo", "Arthur", "Rafi", "Theo", "Liam", "Noah", "Dante", "Leo"
    )
    val lastNames = listOf(
        "Mercier", "Tanaka", "Vance", "Moreau", "Kowalski", "Wijaya", "Lindqvist", "Reyes", "Sterling", "Sato", "Laurent", "Silva"
    )
    val petNames = listOf("Mochi", "Atlas", "Kuro", "Biscuit", "Luna", "Nova", "Pepper")

    val universityMajors: List<String> get() = CareerCatalog.majors

    val careerTemplates: List<CareerInfo> get() = CareerCatalog.fullTimeRoles

    val marketAssets = listOf(
        AssetItem("veh_used", "Reliable Hatchback", AssetCategory.VEHICLE, 9500.0, -0.08, 1200.0),
        AssetItem("veh_ev", "Electric Performance Sedan", AssetCategory.VEHICLE, 46000.0, -0.10, 1800.0),
        AssetItem("veh_super", "Carbon Apex Coupe", AssetCategory.VEHICLE, 195000.0, -0.06, 6500.0),
        AssetItem("re_studio", "Downtown Studio Loft", AssetCategory.REAL_ESTATE, 185000.0, 0.045, 3200.0),
        AssetItem("re_suburb", "Modern Family Home", AssetCategory.REAL_ESTATE, 440000.0, 0.055, 6200.0),
        AssetItem("re_villa", "Coastal Glass Villa", AssetCategory.REAL_ESTATE, 1350000.0, 0.070, 16000.0),
        AssetItem("inv_bonds", "Sovereign Yield Bonds", AssetCategory.INVESTMENT, 5000.0, 0.045, 0.0),
        AssetItem("inv_etf", "Global Equity Index ETF", AssetCategory.INVESTMENT, 10000.0, 0.085, 0.0),
        AssetItem("inv_tech", "Quantum Growth Shares", AssetCategory.INVESTMENT, 25000.0, 0.140, 0.0),
        AssetItem("inv_crypto", "Decentralized Coin Basket", AssetCategory.INVESTMENT, 15000.0, 0.220, 0.0)
    )

    fun nextPromotion(current: CareerInfo): CareerInfo? = CareerCatalog.nextPromotion(current)
}
