package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.R

enum class AppThemeMode(val id: String, val label: String) {
    SYSTEM("system", "Theo thiết bị"),
    LIGHT("light", "Sáng"),
    DARK("dark", "Tối");

    companion object {
        fun fromId(id: String?): AppThemeMode =
            entries.firstOrNull { it.id == id } ?: SYSTEM
    }
}

enum class AppAccentColor(
    val id: String,
    val label: String,
    val lightPrimary: Color,
    val lightContainer: Color,
    val lightOnContainer: Color,
    val darkPrimary: Color,
    val darkContainer: Color,
    val darkOnContainer: Color
) {
    BLUE(
        id = "blue",
        label = "Xanh dương",
        lightPrimary = Color(0xFF1D4ED8),
        lightContainer = Color(0xFFE0EBFF),
        lightOnContainer = Color(0xFF0A2264),
        darkPrimary = Color(0xFF93C5FD),
        darkContainer = Color(0xFF1E3A8A),
        darkOnContainer = Color(0xFFDBEAFE)
    ),
    RED(
        id = "red",
        label = "Đỏ",
        lightPrimary = Color(0xFFDC2626),
        lightContainer = Color(0xFFFEE2E2),
        lightOnContainer = Color(0xFF7F1D1D),
        darkPrimary = Color(0xFFFCA5A5),
        darkContainer = Color(0xFF7F1D1D),
        darkOnContainer = Color(0xFFFEE2E2)
    ),
    YELLOW(
        id = "yellow",
        label = "Vàng",
        lightPrimary = Color(0xFFD97706),
        lightContainer = Color(0xFFFEF3C7),
        lightOnContainer = Color(0xFF78350F),
        darkPrimary = Color(0xFFFCD34D),
        darkContainer = Color(0xFF78350F),
        darkOnContainer = Color(0xFFFEF3C7)
    ),
    GREEN(
        id = "green",
        label = "Xanh lá",
        lightPrimary = Color(0xFF059669),
        lightContainer = Color(0xFFD1FAE5),
        lightOnContainer = Color(0xFF064E3B),
        darkPrimary = Color(0xFF6EE7B7),
        darkContainer = Color(0xFF065F46),
        darkOnContainer = Color(0xFFD1FAE5)
    ),
    PURPLE(
        id = "purple",
        label = "Tím",
        lightPrimary = Color(0xFF7C3AED),
        lightContainer = Color(0xFFEDE9FE),
        lightOnContainer = Color(0xFF4C1D95),
        darkPrimary = Color(0xFFC4B5FD),
        darkContainer = Color(0xFF4C1D95),
        darkOnContainer = Color(0xFFEDE9FE)
    ),
    SKY(
        id = "sky",
        label = "Xanh biển nhạt",
        lightPrimary = Color(0xFF0284C7),
        lightContainer = Color(0xFFE0F2FE),
        lightOnContainer = Color(0xFF0C4A6E),
        darkPrimary = Color(0xFF7DD3FC),
        darkContainer = Color(0xFF075985),
        darkOnContainer = Color(0xFFE0F2FE)
    ),
    BROWN(
        id = "brown",
        label = "Nâu",
        lightPrimary = Color(0xFF8B5A2B),
        lightContainer = Color(0xFFF5E6D3),
        lightOnContainer = Color(0xFF4A2C11),
        darkPrimary = Color(0xFFDDB892),
        darkContainer = Color(0xFF5C3D24),
        darkOnContainer = Color(0xFFF5E6D3)
    ),
    ROSE(
        id = "rose",
        label = "Hồng",
        lightPrimary = Color(0xFFE11D48),
        lightContainer = Color(0xFFFFE4E6),
        lightOnContainer = Color(0xFF881337),
        darkPrimary = Color(0xFFFDA4AF),
        darkContainer = Color(0xFF881337),
        darkOnContainer = Color(0xFFFFE4E6)
    );

    companion object {
        fun fromId(id: String?): AppAccentColor =
            entries.firstOrNull { it.id == id } ?: BLUE
    }
}

enum class AppFontOption(
    val id: String,
    val displayName: String,
    val styleTag: String,
    val fontRes: Int
) {
    BE_VIETNAM_PRO("be_vietnam_pro", "Be Vietnam Pro", "Hiện đại • Việt Nam", R.font.be_vietnam_pro),
    INTER("inter", "Inter", "Sắc nét • UI", R.font.inter),
    ROBOTO("roboto", "Roboto", "Chuẩn Android", R.font.roboto),
    OPEN_SANS("open_sans", "Open Sans", "Dễ đọc", R.font.open_sans),
    MONTSERRAT("montserrat", "Montserrat", "Cá tính", R.font.montserrat),
    PLUS_JAKARTA_SANS("plus_jakarta_sans", "Plus Jakarta Sans", "Thanh lịch", R.font.plus_jakarta_sans),
    NUNITO("nunito", "Nunito", "Tròn trịa", R.font.nunito),
    POPPINS("poppins", "Poppins", "Hình học", R.font.poppins),
    LEXEND("lexend", "Lexend", "Dễ học đọc", R.font.lexend),
    PLAYFAIR_DISPLAY("playfair_display", "Playfair Display", "Sách • Serif", R.font.playfair_display),
    MERRIWEATHER("merriweather", "Merriweather", "Báo chí • Serif", R.font.merriweather),
    LORA("lora", "Lora", "Văn học • Serif", R.font.lora);

    companion object {
        fun fromId(id: String?): AppFontOption =
            entries.firstOrNull { it.id == id } ?: BE_VIETNAM_PRO
    }
}

/**
 * Scales buttons, icons, text, and internal element sizing smoothly with animation
 * while keeping the app filling the exact screen width (never panning/clipping the screen).
 */
enum class UiScalePreset(
    val id: String,
    val label: String,
    val subtitle: String,
    val factor: Float
) {
    P1028("1028", "1028", "Rộng tối đa • Gọn nút", 0.80f),
    P780("780", "780", "Cân đối • Thoáng", 0.90f),
    DEFAULT("default", "Mặc định", "Chuẩn thiết bị", 1.00f),
    P512("512", "512", "Nút & chữ lớn vừa", 1.08f),
    LARGE("large", "Lớn", "Siêu rõ • Nút to", 1.18f);

    companion object {
        fun fromId(id: String?): UiScalePreset =
            entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}
