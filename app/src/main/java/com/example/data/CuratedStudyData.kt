package com.example.data

import com.example.R
import com.example.model.ExternalBankResource
import com.example.model.FlashcardDeck
import com.example.model.FlashcardItem
import com.example.model.GradeOption
import com.example.model.QuestionType
import com.example.model.QuizQuestion
import com.example.model.StudySet
import com.example.model.SubjectMeta

object CuratedStudyData {

    val gradeOptions: List<GradeOption> = listOf(
        GradeOption(6, "Lớp 6", "THCS", "Khởi đầu chương trình mới"),
        GradeOption(7, "Lớp 7", "THCS", "Củng cố nền tảng cốt lõi"),
        GradeOption(8, "Lớp 8", "THCS", "Tăng tốc kiến thức tự nhiên & xã hội"),
        GradeOption(9, "Lớp 9", "THCS", "Ôn thi vào lớp 10"),
        GradeOption(10, "Lớp 10", "THPT", "Làm quen tổ hợp môn THPT"),
        GradeOption(11, "Lớp 11", "THPT", "Chuyên đề nâng cao & kiểm tra định kỳ"),
        GradeOption(12, "Lớp 12", "THPT", "Ôn thi tốt nghiệp THPT & ĐGNL")
    )

    val subjects: List<SubjectMeta> = listOf(
        SubjectMeta(
            id = "math",
            name = "Toán Học",
            shortDesc = "Đại số, giải tích & hình học",
            tag = "Toán",
            imageRes = R.drawable.img_subj_math_1797841582596
        ),
        SubjectMeta(
            id = "physics",
            name = "Vật Lý",
            shortDesc = "Cơ học, điện, sóng & quang học",
            tag = "Lý",
            imageRes = R.drawable.img_subj_physics_1797841582396
        ),
        SubjectMeta(
            id = "chemistry",
            name = "Hoá Học",
            shortDesc = "Chất, phản ứng & bài toán mol",
            tag = "Hoá",
            imageRes = R.drawable.img_subj_chemistry_1797841582096
        ),
        SubjectMeta(
            id = "biology",
            name = "Sinh Học",
            shortDesc = "Tế bào, di truyền & sinh thái",
            tag = "Sinh",
            imageRes = R.drawable.img_subj_biology_1797841584821
        ),
        SubjectMeta(
            id = "history",
            name = "Lịch Sử",
            shortDesc = "Lịch sử Việt Nam & thế giới",
            tag = "Sử",
            imageRes = R.drawable.img_subj_history_1797841583997
        ),
        SubjectMeta(
            id = "cs",
            name = "Tin Học",
            shortDesc = "Thuật toán, lập trình & CSDL",
            tag = "Tin",
            imageRes = R.drawable.img_subj_cs_1797841584197
        ),
        SubjectMeta(
            id = "english",
            name = "Tiếng Anh",
            shortDesc = "Ngữ pháp, từ vựng & đọc hiểu",
            tag = "Anh",
            imageRes = R.drawable.img_subj_english_1797841586148
        )
    )

    fun studySetsForGrade(grade: Int): List<StudySet> {
        val label = "Ngân hàng Lớp $grade"
        val isUpper = grade >= 10
        val isHigh = grade >= 11

        return listOf(
            // 1. Toán Học
            StudySet(
                id = "builtin_math_g$grade",
                title = if (isHigh) "Toán Lớp $grade: Đạo hàm, Hàm số & Hình học" else if (isUpper) "Toán Lớp $grade: Hàm số bậc hai & Vectơ" else "Toán Lớp $grade: Số học, Biểu thức & Hình phẳng",
                subject = "Toán Học",
                description = "Bộ câu hỏi trộn ABCD, Đúng/Sai và Trả lời ngắn bám sát chương trình Toán Lớp $grade.",
                sourceLabel = label,
                questionCount = 5,
                questions = if (isHigh) listOf(
                    QuizQuestion(
                        prompt = "[Lớp $grade] Đạo hàm của hàm số y = x³ - 3x² + 2 là gì?",
                        type = QuestionType.MCQ.name,
                        options = listOf("3x² - 6x", "3x² - 3x", "x² - 6x", "3x² + 6x"),
                        correctAnswer = "3x² - 6x",
                        explanation = "Áp dụng công thức (xⁿ)' = n·xⁿ⁻¹ và đạo hàm hằng số bằng 0.",
                        lessonTag = "Đạo hàm"
                    ),
                    QuizQuestion(
                        prompt = "[Lớp $grade] Hàm số y = (2x + 1)/(x - 1) có tiệm cận ngang y = 2.",
                        type = QuestionType.TRUE_FALSE.name,
                        options = listOf("Đúng", "Sai"),
                        correctAnswer = "Đúng",
                        explanation = "lim (2x + 1)/(x - 1) = 2 khi x → ±∞.",
                        lessonTag = "Tiệm cận"
                    ),
                    QuizQuestion(
                        prompt = "[Lớp $grade] Giá trị cực đại của hàm số y = -x² + 4x + 1 là bao nhiêu?",
                        type = QuestionType.SHORT_ANSWER.name,
                        options = emptyList(),
                        correctAnswer = "5",
                        explanation = "y' = -2x + 4 = 0 ⇒ x = 2 ⇒ y(2) = 5.",
                        lessonTag = "Cực trị"
                    ),
                    QuizQuestion(
                        prompt = "[Lớp $grade] Tập xác định của hàm số y = ln(x - 3) là:",
                        type = QuestionType.MCQ.name,
                        options = listOf("(3; +∞)", "[3; +∞)", "(-∞; 3)", "ℝ \\ {3}"),
                        correctAnswer = "(3; +∞)",
                        explanation = "Điều kiện xác định: x - 3 > 0 ⇔ x > 3.",
                        lessonTag = "Logarit"
                    ),
                    QuizQuestion(
                        prompt = "[Lớp $grade] Tính đạo hàm của f(x) = e²ˣ tại x = 0.",
                        type = QuestionType.SHORT_ANSWER.name,
                        options = emptyList(),
                        correctAnswer = "2",
                        explanation = "f'(x) = 2e²ˣ nên f'(0) = 2.",
                        lessonTag = "Mũ & Logarit"
                    )
                ) else listOf(
                    QuizQuestion(
                        prompt = "[Lớp $grade] Giải phương trình 2x - 6 = 4. Giá trị của x là:",
                        type = QuestionType.MCQ.name,
                        options = listOf("5", "1", "4", "6"),
                        correctAnswer = "5",
                        explanation = "2x = 4 + 6 = 10 ⇒ x = 5.",
                        lessonTag = "Phương trình"
                    ),
                    QuizQuestion(
                        prompt = "[Lớp $grade] Tổng ba góc trong một tam giác luôn bằng 180°.",
                        type = QuestionType.TRUE_FALSE.name,
                        options = listOf("Đúng", "Sai"),
                        correctAnswer = "Đúng",
                        explanation = "Đây là định lý cơ bản về tổng ba góc của tam giác.",
                        lessonTag = "Hình học phẳng"
                    ),
                    QuizQuestion(
                        prompt = "[Lớp $grade] Một hình chữ nhật có chiều dài 8 cm và chiều rộng 5 cm. Diện tích bằng bao nhiêu cm²?",
                        type = QuestionType.SHORT_ANSWER.name,
                        options = emptyList(),
                        correctAnswer = "40",
                        explanation = "S = dài × rộng = 8 × 5 = 40 cm².",
                        lessonTag = "Chu vi & Diện tích"
                    ),
                    QuizQuestion(
                        prompt = "[Lớp $grade] Giá trị của biểu thức 3² + 4² là:",
                        type = QuestionType.MCQ.name,
                        options = listOf("25", "14", "12", "49"),
                        correctAnswer = "25",
                        explanation = "3² + 4² = 9 + 16 = 25.",
                        lessonTag = "Lũy thừa"
                    ),
                    QuizQuestion(
                        prompt = "[Lớp $grade] Hai đường thẳng song song có thể cắt nhau tại một điểm.",
                        type = QuestionType.TRUE_FALSE.name,
                        options = listOf("Đúng", "Sai"),
                        correctAnswer = "Sai",
                        explanation = "Hai đường thẳng song song trên cùng mặt phẳng không có điểm chung.",
                        lessonTag = "Đường thẳng"
                    )
                )
            ),

            // 2. Vật Lý
            StudySet(
                id = "builtin_physics_g$grade",
                title = if (isHigh) "Vật Lý Lớp $grade: Dao động, Sóng & Điện xoay chiều" else "Vật Lý Lớp $grade: Chuyển động, Lực & Năng lượng",
                subject = "Vật Lý",
                description = "Đề ôn tập trắc nghiệm & đúng sai trọng tâm Vật Lý Lớp $grade.",
                sourceLabel = label,
                questionCount = 4,
                questions = if (isHigh) listOf(
                    QuizQuestion(
                        prompt = "[Lớp $grade] Chu kỳ dao động con lắc đơn chiều dài l là:",
                        type = QuestionType.MCQ.name,
                        options = listOf("T = 2π√(l/g)", "T = 2π√(g/l)", "T = √(l/g)", "T = 1/(2π)√(l/g)"),
                        correctAnswer = "T = 2π√(l/g)",
                        explanation = "Công thức chuẩn của con lắc đơn dao động nhỏ.",
                        lessonTag = "Con lắc đơn"
                    ),
                    QuizQuestion(
                        prompt = "[Lớp $grade] Trong dao động điều hòa, gia tốc luôn ngược pha với li độ.",
                        type = QuestionType.TRUE_FALSE.name,
                        options = listOf("Đúng", "Sai"),
                        correctAnswer = "Đúng",
                        explanation = "Vì a = -ω²x nên a luôn ngược pha với x.",
                        lessonTag = "Dao động điều hòa"
                    ),
                    QuizQuestion(
                        prompt = "[Lớp $grade] Sóng cơ có f = 50 Hz, λ = 2 m. Tốc độ truyền sóng (m/s) là:",
                        type = QuestionType.SHORT_ANSWER.name,
                        options = emptyList(),
                        correctAnswer = "100",
                        explanation = "v = λ·f = 2 × 50 = 100 m/s.",
                        lessonTag = "Sóng cơ"
                    ),
                    QuizQuestion(
                        prompt = "[Lớp $grade] Cộng hưởng cơ xảy ra khi tần số ngoại lực bằng tần số riêng.",
                        type = QuestionType.TRUE_FALSE.name,
                        options = listOf("Đúng", "Sai"),
                        correctAnswer = "Đúng",
                        explanation = "Khi f = f₀, biên độ dao động cưỡng bức đạt cực đại.",
                        lessonTag = "Cộng hưởng"
                    )
                ) else listOf(
                    QuizQuestion(
                        prompt = "[Lớp $grade] Đơn vị của lực trong hệ SI là gì?",
                        type = QuestionType.MCQ.name,
                        options = listOf("Newton (N)", "Joule (J)", "Watt (W)", "Pascal (Pa)"),
                        correctAnswer = "Newton (N)",
                        explanation = "Trong hệ đo lường quốc tế SI, đơn vị lực là Newton (N).",
                        lessonTag = "Lực"
                    ),
                    QuizQuestion(
                        prompt = "[Lớp $grade] Một người đi xe đạp quãng đường 30 km trong 2 giờ. Tốc độ trung bình là bao nhiêu km/h?",
                        type = QuestionType.SHORT_ANSWER.name,
                        options = emptyList(),
                        correctAnswer = "15",
                        explanation = "v = s / t = 30 / 2 = 15 km/h.",
                        lessonTag = "Chuyển động"
                    ),
                    QuizQuestion(
                        prompt = "[Lớp $grade] Trọng lực luôn hướng thẳng đứng xuống dưới về phía tâm Trái Đất.",
                        type = QuestionType.TRUE_FALSE.name,
                        options = listOf("Đúng", "Sai"),
                        correctAnswer = "Đúng",
                        explanation = "Trọng lực là lực hút của Trái Đất tác dụng lên vật.",
                        lessonTag = "Trọng lực"
                    ),
                    QuizQuestion(
                        prompt = "[Lớp $grade] Dụng cụ dùng để đo cường độ dòng điện là:",
                        type = QuestionType.MCQ.name,
                        options = listOf("Ampe kế", "Vôn kế", "Nhiệt kế", "Lực kế"),
                        correctAnswer = "Ampe kế",
                        explanation = "Ampe kế mắc nối tiếp trong mạch để đo cường độ dòng điện.",
                        lessonTag = "Điện học"
                    )
                )
            ),

            // 3. Hoá Học
            StudySet(
                id = "builtin_chem_g$grade",
                title = if (isHigh) "Hoá Học Lớp $grade: Hữu cơ, Ester & Kim loại" else "Hoá Học Lớp $grade: Nguyên tử, Dung dịch & Phản ứng",
                subject = "Hoá Học",
                description = "Tổng hợp lý thuyết và câu hỏi tính nhanh Hoá Học Lớp $grade.",
                sourceLabel = label,
                questionCount = 4,
                questions = if (isHigh) listOf(
                    QuizQuestion(
                        prompt = "[Lớp $grade] Công thức của ethyl acetate là:",
                        type = QuestionType.MCQ.name,
                        options = listOf("CH₃COOC₂H₅", "HCOOC₂H₅", "CH₃COOCH₃", "C₂H₅COOCH₃"),
                        correctAnswer = "CH₃COOC₂H₅",
                        explanation = "Tạo bởi acetic acid và ethanol.",
                        lessonTag = "Ester"
                    ),
                    QuizQuestion(
                        prompt = "[Lớp $grade] Phản ứng xà phòng hóa ester là phản ứng một chiều.",
                        type = QuestionType.TRUE_FALSE.name,
                        options = listOf("Đúng", "Sai"),
                        correctAnswer = "Đúng",
                        explanation = "Thủy phân ester trong môi trường kiềm xảy ra một chiều.",
                        lessonTag = "Xà phòng hóa"
                    ),
                    QuizQuestion(
                        prompt = "[Lớp $grade] Kim loại dẫn điện tốt nhất là:",
                        type = QuestionType.MCQ.name,
                        options = listOf("Bạc (Ag)", "Đồng (Cu)", "Vàng (Au)", "Nhôm (Al)"),
                        correctAnswer = "Bạc (Ag)",
                        explanation = "Thứ tự dẫn điện: Ag > Cu > Au > Al > Fe.",
                        lessonTag = "Kim loại"
                    ),
                    QuizQuestion(
                        prompt = "[Lớp $grade] Ở 25°C, nước nguyên chất có pH bằng bao nhiêu?",
                        type = QuestionType.SHORT_ANSWER.name,
                        options = emptyList(),
                        correctAnswer = "7",
                        explanation = "Môi trường trung tính có pH = 7.",
                        lessonTag = "pH"
                    )
                ) else listOf(
                    QuizQuestion(
                        prompt = "[Lớp $grade] Ký hiệu hóa học của nguyên tố Sắt là:",
                        type = QuestionType.MCQ.name,
                        options = listOf("Fe", "S", "Cu", "Zn"),
                        correctAnswer = "Fe",
                        explanation = "Sắt (Ferrum) có ký hiệu là Fe.",
                        lessonTag = "Nguyên tố"
                    ),
                    QuizQuestion(
                        prompt = "[Lớp $grade] Dung dịch acid làm quỳ tím hóa đỏ.",
                        type = QuestionType.TRUE_FALSE.name,
                        options = listOf("Đúng", "Sai"),
                        correctAnswer = "Đúng",
                        explanation = "Acid làm quỳ tím chuyển sang màu đỏ; base làm xanh.",
                        lessonTag = "Acid - Base"
                    ),
                    QuizQuestion(
                        prompt = "[Lớp $grade] Khối lượng mol của nước (H₂O) là bao nhiêu g/mol?",
                        type = QuestionType.SHORT_ANSWER.name,
                        options = emptyList(),
                        correctAnswer = "18",
                        explanation = "M(H₂O) = 2×1 + 16 = 18 g/mol.",
                        lessonTag = "Mol"
                    ),
                    QuizQuestion(
                        prompt = "[Lớp $grade] Khí chiếm tỉ lệ lớn nhất trong không khí là:",
                        type = QuestionType.MCQ.name,
                        options = listOf("Nitrogen (N₂)", "Oxygen (O₂)", "Carbon dioxide (CO₂)", "Argon (Ar)"),
                        correctAnswer = "Nitrogen (N₂)",
                        explanation = "Nitrogen chiếm khoảng 78% thể tích không khí.",
                        lessonTag = "Không khí"
                    )
                )
            ),

            // 4. Sinh Học
            StudySet(
                id = "builtin_bio_g$grade",
                title = if (isUpper) "Sinh Học Lớp $grade: Tế bào, Di truyền & Tiến hóa" else "Sinh Học Lớp $grade: Cơ thể sống, Thực vật & Sinh thái",
                subject = "Sinh Học",
                description = "Câu hỏi ôn tập Sinh Học Lớp $grade kèm giải thích ngắn gọn.",
                sourceLabel = label,
                questionCount = 4,
                questions = listOf(
                    QuizQuestion(
                        prompt = "[Lớp $grade] Bào quan nào được ví là 'nhà máy năng lượng' của tế bào?",
                        type = QuestionType.MCQ.name,
                        options = listOf("Ti thể", "Lục lạp", "Ribosome", "Bộ máy Golgi"),
                        correctAnswer = "Ti thể",
                        explanation = "Ti thể thực hiện hô hấp tế bào tạo ra ATP cung cấp năng lượng.",
                        lessonTag = "Tế bào"
                    ),
                    QuizQuestion(
                        prompt = "[Lớp $grade] Trong quá trình quang hợp, cây xanh hấp thụ khí CO₂ và thải ra khí O₂.",
                        type = QuestionType.TRUE_FALSE.name,
                        options = listOf("Đúng", "Sai"),
                        correctAnswer = "Đúng",
                        explanation = "Diệp lục hấp thụ ánh sáng chuyển CO₂ và H₂O thành chất hữu cơ và O₂.",
                        lessonTag = "Quang hợp"
                    ),
                    QuizQuestion(
                        prompt = if (isUpper) "[Lớp $grade] Ở người bình thường, bộ nhiễm sắc thể lưỡng bội (2n) gồm bao nhiêu NST?" else "[Lớp $grade] Quả tim của người có mấy ngăn?",
                        type = QuestionType.SHORT_ANSWER.name,
                        options = emptyList(),
                        correctAnswer = if (isUpper) "46" else "4",
                        explanation = if (isUpper) "Bộ NST lưỡng bội ở người là 2n = 46 (23 cặp NST)." else "Tim người có 4 ngăn: 2 tâm nhĩ và 2 tâm thất.",
                        lessonTag = if (isUpper) "Di truyền học" else "Cơ thể người"
                    ),
                    QuizQuestion(
                        prompt = "[Lớp $grade] Đơn phân cấu tạo nên phân tử DNA là:",
                        type = QuestionType.MCQ.name,
                        options = listOf("Nucleotide", "Amino acid", "Glucose", "Acid béo"),
                        correctAnswer = "Nucleotide",
                        explanation = "DNA được cấu tạo từ 4 loại nucleotide: A, T, G, C.",
                        lessonTag = "Sinh học phân tử"
                    )
                )
            ),

            // 5. Lịch Sử
            StudySet(
                id = "builtin_hist_g$grade",
                title = if (isUpper) "Lịch Sử Lớp $grade: Việt Nam & Thế giới hiện đại" else "Lịch Sử Lớp $grade: Các triều đại & Mốc lịch sử trọng tâm",
                subject = "Lịch Sử",
                description = "Ôn tập sự kiện, ngày tháng và ý nghĩa lịch sử Lớp $grade.",
                sourceLabel = label,
                questionCount = 4,
                questions = listOf(
                    QuizQuestion(
                        prompt = "[Lớp $grade] Chiến thắng Điện Biên Phủ kết thúc thắng lợi vào ngày nào?",
                        type = QuestionType.MCQ.name,
                        options = listOf("7/5/1954", "19/8/1945", "2/9/1945", "30/4/1975"),
                        correctAnswer = "7/5/1954",
                        explanation = "Chiều ngày 7/5/1954, chiến dịch Điện Biên Phủ toàn thắng.",
                        lessonTag = "Kháng chiến chống Pháp"
                    ),
                    QuizQuestion(
                        prompt = "[Lớp $grade] Ngày 2/9/1945, Chủ tịch Hồ Chí Minh đọc Tuyên ngôn Độc lập tại Quảng trường Ba Đình.",
                        type = QuestionType.TRUE_FALSE.name,
                        options = listOf("Đúng", "Sai"),
                        correctAnswer = "Đúng",
                        explanation = "Khai sinh nước Việt Nam Dân chủ Cộng hòa.",
                        lessonTag = "Cách mạng tháng Tám"
                    ),
                    QuizQuestion(
                        prompt = "[Lớp $grade] Chiến dịch Hồ Chí Minh toàn thắng vào năm nào?",
                        type = QuestionType.SHORT_ANSWER.name,
                        options = emptyList(),
                        correctAnswer = "1975",
                        explanation = "Ngày 30/4/1975 giải phóng miền Nam, thống nhất đất nước.",
                        lessonTag = "Kháng chiến chống Mỹ"
                    ),
                    QuizQuestion(
                        prompt = "[Lớp $grade] Hiệp định Paris về chấm dứt chiến tranh, lập lại hòa bình ở Việt Nam được ký năm nào?",
                        type = QuestionType.MCQ.name,
                        options = listOf("1973", "1954", "1968", "1975"),
                        correctAnswer = "1973",
                        explanation = "Hiệp định Paris được ký kết ngày 27/1/1973.",
                        lessonTag = "Ngoại giao"
                    )
                )
            ),

            // 6. Tin Học
            StudySet(
                id = "builtin_cs_g$grade",
                title = if (isUpper) "Tin Học Lớp $grade: Thuật toán, Python & Cơ sở dữ liệu" else "Tin Học Lớp $grade: Máy tính, Mạng & Tư duy lập trình",
                subject = "Tin Học",
                description = "Bài luyện trắc nghiệm, đúng sai và tư duy logic Tin Học Lớp $grade.",
                sourceLabel = label,
                questionCount = 4,
                questions = listOf(
                    QuizQuestion(
                        prompt = "[Lớp $grade] Trong hệ nhị phân, số 5 ở hệ thập phân được biểu diễn là:",
                        type = QuestionType.MCQ.name,
                        options = listOf("101", "110", "100", "111"),
                        correctAnswer = "101",
                        explanation = "5 = 1×2² + 0×2¹ + 1×2⁰ = 101₂.",
                        lessonTag = "Biểu diễn thông tin"
                    ),
                    QuizQuestion(
                        prompt = "[Lớp $grade] RAM là bộ nhớ truy cập ngẫu nhiên và sẽ mất dữ liệu khi tắt nguồn điện.",
                        type = QuestionType.TRUE_FALSE.name,
                        options = listOf("Đúng", "Sai"),
                        correctAnswer = "Đúng",
                        explanation = "RAM là bộ nhớ khả biến (volatile), khác với ổ cứng hay ROM.",
                        lessonTag = "Phần cứng máy tính"
                    ),
                    QuizQuestion(
                        prompt = "[Lớp $grade] 1 Byte bằng bao nhiêu bit?",
                        type = QuestionType.SHORT_ANSWER.name,
                        options = emptyList(),
                        correctAnswer = "8",
                        explanation = "Theo quy ước chuẩn, 1 Byte = 8 bit.",
                        lessonTag = "Đơn vị dữ liệu"
                    ),
                    QuizQuestion(
                        prompt = "[Lớp $grade] Cấu trúc nào dùng để lặp đi lặp lại một khối lệnh trong lập trình?",
                        type = QuestionType.MCQ.name,
                        options = listOf("Vòng lặp (for/while)", "Biến (variable)", "Hằng (constant)", "Chú thích (comment)"),
                        correctAnswer = "Vòng lặp (for/while)",
                        explanation = "Cấu trúc lặp giúp thực thi lặp lại lệnh khi điều kiện còn thỏa mãn.",
                        lessonTag = "Lập trình cơ bản"
                    )
                )
            ),

            // 7. Tiếng Anh
            StudySet(
                id = "builtin_eng_g$grade",
                title = "Tiếng Anh Lớp $grade: Ngữ pháp, Từ vựng & Phát âm",
                subject = "Tiếng Anh",
                description = "Tổng hợp thì động từ, giới từ, phát âm và câu điều kiện Lớp $grade.",
                sourceLabel = label,
                questionCount = 4,
                questions = listOf(
                    QuizQuestion(
                        prompt = "[Lớp $grade] If I _____ harder last semester, I would have passed with high marks.",
                        type = QuestionType.MCQ.name,
                        options = listOf("had studied", "studied", "have studied", "would study"),
                        correctAnswer = "had studied",
                        explanation = "Câu điều kiện loại 3: If + S + had + V3/ed, S + would have + V3/ed.",
                        lessonTag = "Conditionals"
                    ),
                    QuizQuestion(
                        prompt = "[Lớp $grade] Không được dùng đại từ 'that' trong mệnh đề quan hệ không xác định (sau dấu phẩy).",
                        type = QuestionType.TRUE_FALSE.name,
                        options = listOf("Đúng", "Sai"),
                        correctAnswer = "Đúng",
                        explanation = "Trong mệnh đề quan hệ có dấu phẩy chỉ dùng who/whom/which/whose.",
                        lessonTag = "Relative Clauses"
                    ),
                    QuizQuestion(
                        prompt = "[Lớp $grade] Điền giới từ: She is very interested ___ learning coding.",
                        type = QuestionType.SHORT_ANSWER.name,
                        options = emptyList(),
                        correctAnswer = "in",
                        explanation = "Cấu trúc cố định: to be interested in + N/V-ing.",
                        lessonTag = "Prepositions"
                    ),
                    QuizQuestion(
                        prompt = "[Lớp $grade] Choose the word with a different -ed pronunciation:",
                        type = QuestionType.MCQ.name,
                        options = listOf("wanted", "watched", "stopped", "laughed"),
                        correctAnswer = "wanted",
                        explanation = "wanted phát âm đuôi /ɪd/, các từ còn lại phát âm /t/.",
                        lessonTag = "Pronunciation"
                    )
                )
            )
        ) + extraSoGdSetsForGrade(grade)
    }

    private fun extraSoGdSetsForGrade(grade: Int): List<StudySet> {
        val examTag = when (grade) {
            9 -> "Sở GD&ĐT (Thi vào 10) • Lớp 9"
            12 -> "Sở GD&ĐT (Thi TN THPT) • Lớp 12"
            in 10..11 -> "Sở GD&ĐT (THPT) • Lớp $grade"
            else -> "Ngân hàng đề & Phòng/Sở GD&ĐT • Lớp $grade"
        }
        val isUpper = grade >= 10
        val isHigh = grade >= 11

        return listOf(
            StudySet(
                id = "builtin_sogd_math_g$grade",
                title = "Toán Lớp $grade: Tuyển chọn Sở GD&ĐT",
                subject = "Toán Học",
                description = "Câu hỏi trích lọc từ đề khảo sát, thi thử & ngân hàng đề Sở GD&ĐT Lớp $grade.",
                sourceLabel = examTag,
                questionCount = 4,
                questions = when {
                    grade == 12 -> listOf(
                        QuizQuestion(
                            prompt = "[Sở GD&ĐT Lớp 12] Hàm số y = x³ - 3x + 2 nghịch biến trên khoảng nào?",
                            type = QuestionType.MCQ.name,
                            options = listOf("(-1; 1)", "(-∞; -1)", "(1; +∞)", "(-1; +∞)"),
                            correctAnswer = "(-1; 1)",
                            explanation = "y' = 3x² - 3 < 0 ⇔ -1 < x < 1.",
                            lessonTag = "Sở GD&ĐT • Đơn điệu"
                        ),
                        QuizQuestion(
                            prompt = "[Sở GD&ĐT Lớp 12] Tích phân ∫₀¹ 3x² dx bằng:",
                            type = QuestionType.SHORT_ANSWER.name,
                            options = emptyList(),
                            correctAnswer = "1",
                            explanation = "Nguyên hàm là x³, thế cận từ 0 đến 1 được 1³ - 0³ = 1.",
                            lessonTag = "Sở GD&ĐT • Tích phân"
                        ),
                        QuizQuestion(
                            prompt = "[Sở GD&ĐT Lớp 12] Trong không gian Oxyz, vectơ pháp tuyến của mặt phẳng 2x - y + 3z - 1 = 0 là (2; -1; 3).",
                            type = QuestionType.TRUE_FALSE.name,
                            options = listOf("Đúng", "Sai"),
                            correctAnswer = "Đúng",
                            explanation = "Mặt phẳng Ax + By + Cz + D = 0 có vectơ pháp tuyến (A; B; C).",
                            lessonTag = "Sở GD&ĐT • Oxyz"
                        ),
                        QuizQuestion(
                            prompt = "[Sở GD&ĐT Lớp 12] Với a > 0, giá trị của log₂(8a) - log₂(a) là:",
                            type = QuestionType.MCQ.name,
                            options = listOf("3", "8", "2", "4"),
                            correctAnswer = "3",
                            explanation = "log₂(8a/a) = log₂(8) = 3.",
                            lessonTag = "Sở GD&ĐT • Logarit"
                        )
                    )
                    isHigh -> listOf(
                        QuizQuestion(
                            prompt = "[Sở GD&ĐT Lớp $grade] Nghiệm của phương trình 2ˣ = 16 là:",
                            type = QuestionType.SHORT_ANSWER.name,
                            options = emptyList(),
                            correctAnswer = "4",
                            explanation = "2ˣ = 2⁴ ⇒ x = 4.",
                            lessonTag = "Sở GD&ĐT • Phương trình mũ"
                        ),
                        QuizQuestion(
                            prompt = "[Sở GD&ĐT Lớp $grade] Hàm số y = sin x có chu kỳ tuần hoàn nhỏ nhất là 2π.",
                            type = QuestionType.TRUE_FALSE.name,
                            options = listOf("Đúng", "Sai"),
                            correctAnswer = "Đúng",
                            explanation = "Hàm sin x và cos x tuần hoàn với chu kỳ 2π.",
                            lessonTag = "Sở GD&ĐT • Lượng giác"
                        ),
                        QuizQuestion(
                            prompt = "[Sở GD&ĐT Lớp $grade] Cấp số cộng có u₁ = 3 và công sai d = 4. Giá trị u₅ là:",
                            type = QuestionType.MCQ.name,
                            options = listOf("19", "15", "23", "12"),
                            correctAnswer = "19",
                            explanation = "u₅ = u₁ + 4d = 3 + 4×4 = 19.",
                            lessonTag = "Sở GD&ĐT • Cấp số cộng"
                        ),
                        QuizQuestion(
                            prompt = "[Sở GD&ĐT Lớp $grade] Số cách chọn 2 học sinh từ 5 học sinh là:",
                            type = QuestionType.MCQ.name,
                            options = listOf("10", "20", "25", "5"),
                            correctAnswer = "10",
                            explanation = "C(5, 2) = 5×4 / 2 = 10.",
                            lessonTag = "Sở GD&ĐT • Tổ hợp"
                        )
                    )
                    isUpper -> listOf(
                        QuizQuestion(
                            prompt = "[Sở GD&ĐT Lớp 10] Đỉnh của parabol y = x² - 4x + 5 có hoành độ bằng:",
                            type = QuestionType.SHORT_ANSWER.name,
                            options = emptyList(),
                            correctAnswer = "2",
                            explanation = "x_I = -b/(2a) = 4/2 = 2.",
                            lessonTag = "Sở GD&ĐT • Hàm số bậc hai"
                        ),
                        QuizQuestion(
                            prompt = "[Sở GD&ĐT Lớp 10] Trong mặt phẳng Oxy, hai vectơ a = (2; -4) và b = (1; -2) cùng phương.",
                            type = QuestionType.TRUE_FALSE.name,
                            options = listOf("Đúng", "Sai"),
                            correctAnswer = "Đúng",
                            explanation = "Vì a = 2b nên hai vectơ cùng phương.",
                            lessonTag = "Sở GD&ĐT • Vectơ"
                        ),
                        QuizQuestion(
                            prompt = "[Sở GD&ĐT Lớp 10] Tập nghiệm của bất phương trình x² - 9 ≤ 0 là:",
                            type = QuestionType.MCQ.name,
                            options = listOf("[-3; 3]", "(-3; 3)", "(-∞; -3] ∪ [3; +∞)", "[0; 3]"),
                            correctAnswer = "[-3; 3]",
                            explanation = "x² ≤ 9 ⇔ -3 ≤ x ≤ 3.",
                            lessonTag = "Sở GD&ĐT • Bất phương trình"
                        ),
                        QuizQuestion(
                            prompt = "[Sở GD&ĐT Lớp 10] Giá trị cos 60° bằng:",
                            type = QuestionType.MCQ.name,
                            options = listOf("1/2", "√3/2", "√2/2", "0"),
                            correctAnswer = "1/2",
                            explanation = "Theo bảng giá trị lượng giác cơ bản, cos 60° = 0.5.",
                            lessonTag = "Sở GD&ĐT • Lượng giác"
                        )
                    )
                    grade == 9 -> listOf(
                        QuizQuestion(
                            prompt = "[Sở GD&ĐT Thi vào 10] Phương trình x² - 5x + 6 = 0 có tổng hai nghiệm bằng:",
                            type = QuestionType.SHORT_ANSWER.name,
                            options = emptyList(),
                            correctAnswer = "5",
                            explanation = "Theo hệ thức Viète: x₁ + x₂ = -b/a = 5.",
                            lessonTag = "Sở GD&ĐT • Viète"
                        ),
                        QuizQuestion(
                            prompt = "[Sở GD&ĐT Thi vào 10] Điều kiện xác định của biểu thức √(x - 2) là x ≥ 2.",
                            type = QuestionType.TRUE_FALSE.name,
                            options = listOf("Đúng", "Sai"),
                            correctAnswer = "Đúng",
                            explanation = "Căn bậc hai số học xác định khi biểu thức dưới dấu căn không âm.",
                            lessonTag = "Sở GD&ĐT • Căn thức"
                        ),
                        QuizQuestion(
                            prompt = "[Sở GD&ĐT Thi vào 10] Góc nội tiếp chắn nửa đường tròn có số đo bằng:",
                            type = QuestionType.MCQ.name,
                            options = listOf("90°", "180°", "60°", "45°"),
                            correctAnswer = "90°",
                            explanation = "Góc nội tiếp chắn nửa đường tròn là góc vuông (90°).",
                            lessonTag = "Sở GD&ĐT • Đường tròn"
                        ),
                        QuizQuestion(
                            prompt = "[Sở GD&ĐT Thi vào 10] Hệ phương trình {x + y = 7; x - y = 1} có nghiệm (x; y) là:",
                            type = QuestionType.MCQ.name,
                            options = listOf("(4; 3)", "(3; 4)", "(5; 2)", "(2; 5)"),
                            correctAnswer = "(4; 3)",
                            explanation = "Cộng hai vế được 2x = 8 ⇒ x = 4, suy ra y = 3.",
                            lessonTag = "Sở GD&ĐT • Hệ phương trình"
                        )
                    )
                    else -> listOf(
                        QuizQuestion(
                            prompt = "[Đề Sở/Phòng GD&ĐT Lớp $grade] Giá trị của biểu thức 2·(15 - 7) + 4² là:",
                            type = QuestionType.MCQ.name,
                            options = listOf("32", "24", "28", "36"),
                            correctAnswer = "32",
                            explanation = "2×8 + 16 = 16 + 16 = 32.",
                            lessonTag = "Sở GD&ĐT • Số học"
                        ),
                        QuizQuestion(
                            prompt = "[Đề Sở/Phòng GD&ĐT Lớp $grade] Hai góc bù nhau có tổng số đo bằng 180°.",
                            type = QuestionType.TRUE_FALSE.name,
                            options = listOf("Đúng", "Sai"),
                            correctAnswer = "Đúng",
                            explanation = "Theo định nghĩa hai góc bù nhau có tổng bằng 180°.",
                            lessonTag = "Sở GD&ĐT • Góc"
                        ),
                        QuizQuestion(
                            prompt = "[Đề Sở/Phòng GD&ĐT Lớp $grade] Tìm x biết 3x + 5 = 20:",
                            type = QuestionType.SHORT_ANSWER.name,
                            options = emptyList(),
                            correctAnswer = "5",
                            explanation = "3x = 15 ⇒ x = 5.",
                            lessonTag = "Sở GD&ĐT • Tìm x"
                        ),
                        QuizQuestion(
                            prompt = "[Đề Sở/Phòng GD&ĐT Lớp $grade] Chu vi hình vuông có cạnh 6 cm là:",
                            type = QuestionType.MCQ.name,
                            options = listOf("24 cm", "36 cm", "12 cm", "18 cm"),
                            correctAnswer = "24 cm",
                            explanation = "Chu vi = 4 × 6 = 24 cm.",
                            lessonTag = "Sở GD&ĐT • Hình học"
                        )
                    )
                }
            ),
            StudySet(
                id = "builtin_sogd_phys_g$grade",
                title = "Vật Lý Lớp $grade: Ngân hàng đề Sở GD&ĐT",
                subject = "Vật Lý",
                description = "Tuyển tập câu hỏi chuẩn đề thi & khảo sát Sở GD&ĐT Vật Lý Lớp $grade.",
                sourceLabel = examTag,
                questionCount = 3,
                questions = if (isHigh) listOf(
                    QuizQuestion(
                        prompt = "[Sở GD&ĐT Lớp $grade] Một vật dao động điều hòa với phương trình x = 4cos(10πt) cm. Biên độ dao động là bao nhiêu cm?",
                        type = QuestionType.SHORT_ANSWER.name,
                        options = emptyList(),
                        correctAnswer = "4",
                        explanation = "Phương trình x = Acos(ωt + φ) cho biết biên độ A = 4 cm.",
                        lessonTag = "Sở GD&ĐT • Dao động"
                    ),
                    QuizQuestion(
                        prompt = "[Sở GD&ĐT Lớp $grade] Sóng điện từ truyền được trong chân không.",
                        type = QuestionType.TRUE_FALSE.name,
                        options = listOf("Đúng", "Sai"),
                        correctAnswer = "Đúng",
                        explanation = "Khác sóng cơ, sóng điện từ lan truyền được trong chân không với tốc độ c.",
                        lessonTag = "Sở GD&ĐT • Sóng điện từ"
                    ),
                    QuizQuestion(
                        prompt = "[Sở GD&ĐT Lớp $grade] Công thức tính tần số góc của con lắc lò xo độ cứng k, khối lượng m là:",
                        type = QuestionType.MCQ.name,
                        options = listOf("ω = √(k/m)", "ω = √(m/k)", "ω = 2π√(m/k)", "ω = k/m"),
                        correctAnswer = "ω = √(k/m)",
                        explanation = "Tần số góc con lắc lò xo là ω = √(k/m).",
                        lessonTag = "Sở GD&ĐT • Con lắc lò xo"
                    )
                ) else listOf(
                    QuizQuestion(
                        prompt = "[Sở GD&ĐT Lớp $grade] Công thức tính khối lượng riêng D theo khối lượng m và thể tích V là:",
                        type = QuestionType.MCQ.name,
                        options = listOf("D = m / V", "D = m · V", "D = V / m", "D = P / V"),
                        correctAnswer = "D = m / V",
                        explanation = "Khối lượng riêng bằng khối lượng chia thể tích.",
                        lessonTag = "Sở GD&ĐT • Khối lượng riêng"
                    ),
                    QuizQuestion(
                        prompt = "[Sở GD&ĐT Lớp $grade] Áp suất chất lỏng phụ thuộc vào độ sâu và trọng lượng riêng của chất lỏng.",
                        type = QuestionType.TRUE_FALSE.name,
                        options = listOf("Đúng", "Sai"),
                        correctAnswer = "Đúng",
                        explanation = "Theo công thức p = d·h.",
                        lessonTag = "Sở GD&ĐT • Áp suất"
                    ),
                    QuizQuestion(
                        prompt = "[Sở GD&ĐT Lớp $grade] Một vật chuyển động thẳng đều với tốc độ 12 m/s trong 5 giây đi được bao nhiêu mét?",
                        type = QuestionType.SHORT_ANSWER.name,
                        options = emptyList(),
                        correctAnswer = "60",
                        explanation = "s = v·t = 12 × 5 = 60 m.",
                        lessonTag = "Sở GD&ĐT • Động học"
                    )
                )
            ),
            StudySet(
                id = "builtin_sogd_chem_g$grade",
                title = "Hoá Học Lớp $grade: Ngân hàng đề Sở GD&ĐT",
                subject = "Hoá Học",
                description = "Câu hỏi lý thuyết và bài tập chuẩn đề Sở GD&ĐT Hoá Học Lớp $grade.",
                sourceLabel = examTag,
                questionCount = 3,
                questions = if (isUpper) listOf(
                    QuizQuestion(
                        prompt = "[Sở GD&ĐT Lớp $grade] Số hiệu nguyên tử của nguyên tố Oxygen (O) là:",
                        type = QuestionType.SHORT_ANSWER.name,
                        options = emptyList(),
                        correctAnswer = "8",
                        explanation = "Oxygen có Z = 8, thuộc ô số 8 trong bảng tuần hoàn.",
                        lessonTag = "Sở GD&ĐT • Nguyên tử"
                    ),
                    QuizQuestion(
                        prompt = "[Sở GD&ĐT Lớp $grade] Trong phản ứng oxi hóa – khử, chất khử là chất nhường electron.",
                        type = QuestionType.TRUE_FALSE.name,
                        options = listOf("Đúng", "Sai"),
                        correctAnswer = "Đúng",
                        explanation = "Khử cho – O nhận: chất khử nhường electron và tăng số oxi hóa.",
                        lessonTag = "Sở GD&ĐT • Oxi hóa - khử"
                    ),
                    QuizQuestion(
                        prompt = "[Sở GD&ĐT Lớp $grade] Ở điều kiện chuẩn (25°C, 1 bar), 1 mol chất khí bất kỳ chiếm thể tích bằng:",
                        type = QuestionType.MCQ.name,
                        options = listOf("24,79 lít", "22,4 lít", "18 lít", "24 lít"),
                        correctAnswer = "24,79 lít",
                        explanation = "Theo chương trình GDPT 2018, 1 mol khí ở đkc (25°C, 1 bar) có V = 24,79 L.",
                        lessonTag = "Sở GD&ĐT • Mol khí"
                    )
                ) else listOf(
                    QuizQuestion(
                        prompt = "[Sở GD&ĐT Lớp $grade] Công thức hóa học của khí Carbon dioxide là:",
                        type = QuestionType.MCQ.name,
                        options = listOf("CO₂", "CO", "SO₂", "CH₄"),
                        correctAnswer = "CO₂",
                        explanation = "Carbon dioxide gồm 1 nguyên tử C và 2 nguyên tử O.",
                        lessonTag = "Sở GD&ĐT • Công thức"
                    ),
                    QuizQuestion(
                        prompt = "[Sở GD&ĐT Lớp $grade] Theo định luật bảo toàn khối lượng, tổng khối lượng các chất sản phẩm bằng tổng khối lượng các chất tham gia phản ứng.",
                        type = QuestionType.TRUE_FALSE.name,
                        options = listOf("Đúng", "Sai"),
                        correctAnswer = "Đúng",
                        explanation = "Số nguyên tử mỗi nguyên tố được bảo toàn trước và sau phản ứng.",
                        lessonTag = "Sở GD&ĐT • Bảo toàn khối lượng"
                    ),
                    QuizQuestion(
                        prompt = "[Sở GD&ĐT Lớp $grade] Nguyên tử khối của nguyên tố Carbon (C) là bao nhiêu amu?",
                        type = QuestionType.SHORT_ANSWER.name,
                        options = emptyList(),
                        correctAnswer = "12",
                        explanation = "Carbon có khối lượng nguyên tử chuẩn là 12 amu.",
                        lessonTag = "Sở GD&ĐT • Nguyên tử khối"
                    )
                )
            ),
            StudySet(
                id = "builtin_sogd_bio_g$grade",
                title = "Sinh Học Lớp $grade: Ngân hàng đề Sở GD&ĐT",
                subject = "Sinh Học",
                description = "Đề ôn tập Sinh Học Lớp $grade trích lọc từ các Sở GD&ĐT.",
                sourceLabel = examTag,
                questionCount = 3,
                questions = listOf(
                    QuizQuestion(
                        prompt = "[Sở GD&ĐT Lớp $grade] Đơn vị cấu tạo và chức năng cơ bản của mọi cơ thể sống là:",
                        type = QuestionType.MCQ.name,
                        options = listOf("Tế bào", "Mô", "Cơ quan", "Phân tử"),
                        correctAnswer = "Tế bào",
                        explanation = "Mọi cơ thể sống đều được cấu tạo từ tế bào.",
                        lessonTag = "Sở GD&ĐT • Tế bào"
                    ),
                    QuizQuestion(
                        prompt = "[Sở GD&ĐT Lớp $grade] Hô hấp tế bào giúp phân giải chất hữu cơ để giải phóng năng lượng ATP.",
                        type = QuestionType.TRUE_FALSE.name,
                        options = listOf("Đúng", "Sai"),
                        correctAnswer = "Đúng",
                        explanation = "Hô hấp tế bào chuyển hóa năng lượng hóa học trong glucose thành ATP.",
                        lessonTag = "Sở GD&ĐT • Chuyển hóa"
                    ),
                    QuizQuestion(
                        prompt = "[Sở GD&ĐT Lớp $grade] Phân tử DNA được cấu tạo từ mấy loại nucleotide?",
                        type = QuestionType.SHORT_ANSWER.name,
                        options = emptyList(),
                        correctAnswer = "4",
                        explanation = "DNA gồm 4 loại đơn phân A, T, G, C.",
                        lessonTag = "Sở GD&ĐT • Di truyền"
                    )
                )
            ),
            StudySet(
                id = "builtin_sogd_hist_g$grade",
                title = "Lịch Sử Lớp $grade: Ngân hàng đề Sở GD&ĐT",
                subject = "Lịch Sử",
                description = "Câu hỏi trắc nghiệm & sự kiện lịch sử chuẩn đề Sở GD&ĐT Lớp $grade.",
                sourceLabel = examTag,
                questionCount = 3,
                questions = listOf(
                    QuizQuestion(
                        prompt = "[Sở GD&ĐT Lớp $grade] Chiến thắng Bạch Đằng năm 938 đánh bại quân Nam Hán do ai lãnh đạo?",
                        type = QuestionType.MCQ.name,
                        options = listOf("Ngô Quyền", "Lý Thường Kiệt", "Trần Hưng Đạo", "Lê Lợi"),
                        correctAnswer = "Ngô Quyền",
                        explanation = "Năm 938, Ngô Quyền đánh thắng quân Nam Hán trên sông Bạch Đằng.",
                        lessonTag = "Sở GD&ĐT • Lịch sử VN"
                    ),
                    QuizQuestion(
                        prompt = "[Sở GD&ĐT Lớp $grade] Cách mạng tháng Tám năm 1945 thành công đã mở ra kỷ nguyên độc lập, tự do cho dân tộc Việt Nam.",
                        type = QuestionType.TRUE_FALSE.name,
                        options = listOf("Đúng", "Sai"),
                        correctAnswer = "Đúng",
                        explanation = "Ngày 2/9/1945 nước Việt Nam Dân chủ Cộng hòa ra đời.",
                        lessonTag = "Sở GD&ĐT • Hiện đại"
                    ),
                    QuizQuestion(
                        prompt = "[Sở GD&ĐT Lớp $grade] Công cuộc Đổi mới ở Việt Nam được Đảng Cộng sản Việt Nam đề ra từ năm nào?",
                        type = QuestionType.SHORT_ANSWER.name,
                        options = emptyList(),
                        correctAnswer = "1986",
                        explanation = "Đại hội VI (tháng 12/1986) khởi xướng công cuộc Đổi mới.",
                        lessonTag = "Sở GD&ĐT • Đổi mới"
                    )
                )
            ),
            StudySet(
                id = "builtin_sogd_cs_g$grade",
                title = "Tin Học Lớp $grade: Ngân hàng đề Sở GD&ĐT",
                subject = "Tin Học",
                description = "Bài luyện thuật toán, dữ liệu và lập trình theo đề Sở GD&ĐT Lớp $grade.",
                sourceLabel = examTag,
                questionCount = 3,
                questions = listOf(
                    QuizQuestion(
                        prompt = "[Sở GD&ĐT Lớp $grade] Để biểu diễn số 10 thập phân sang hệ nhị phân ta được kết quả:",
                        type = QuestionType.SHORT_ANSWER.name,
                        options = emptyList(),
                        correctAnswer = "1010",
                        explanation = "10 = 1×2³ + 0×2² + 1×2¹ + 0×2⁰ = 1010₂.",
                        lessonTag = "Sở GD&ĐT • Nhị phân"
                    ),
                    QuizQuestion(
                        prompt = "[Sở GD&ĐT Lớp $grade] Thuật toán tìm kiếm nhị phân yêu cầu dãy dữ liệu đầu vào phải được sắp xếp thứ tự.",
                        type = QuestionType.TRUE_FALSE.name,
                        options = listOf("Đúng", "Sai"),
                        correctAnswer = "Đúng",
                        explanation = "Tìm kiếm nhị phân chia đôi dựa trên thứ tự tăng/giảm dần.",
                        lessonTag = "Sở GD&ĐT • Thuật toán"
                    ),
                    QuizQuestion(
                        prompt = "[Sở GD&ĐT Lớp $grade] Thiết bị nào sau đây đóng vai trò xử lý trung tâm của máy tính?",
                        type = QuestionType.MCQ.name,
                        options = listOf("CPU", "Bàn phím", "Màn hình", "Máy in"),
                        correctAnswer = "CPU",
                        explanation = "CPU (Central Processing Unit) thực hiện các phép toán và điều khiển.",
                        lessonTag = "Sở GD&ĐT • Phần cứng"
                    )
                )
            ),
            StudySet(
                id = "builtin_sogd_eng_g$grade",
                title = "Tiếng Anh Lớp $grade: Đề thi Sở GD&ĐT",
                subject = "Tiếng Anh",
                description = "Ngữ âm, từ vựng & cấu trúc câu trích từ ngân hàng đề Sở GD&ĐT Lớp $grade.",
                sourceLabel = examTag,
                questionCount = 3,
                questions = listOf(
                    QuizQuestion(
                        prompt = "[Sở GD&ĐT Lớp $grade] She enjoys _____ English books in her free time.",
                        type = QuestionType.MCQ.name,
                        options = listOf("reading", "read", "to read", "reads"),
                        correctAnswer = "reading",
                        explanation = "Cấu trúc enjoy + V-ing.",
                        lessonTag = "Sở GD&ĐT • Gerund"
                    ),
                    QuizQuestion(
                        prompt = "[Sở GD&ĐT Lớp $grade] Động từ sau 'used to' (đã từng) luôn ở dạng nguyên thể không 'to' (V-inf).",
                        type = QuestionType.TRUE_FALSE.name,
                        options = listOf("Đúng", "Sai"),
                        correctAnswer = "Đúng",
                        explanation = "S + used to + V-inf diễn tả thói quen trong quá khứ.",
                        lessonTag = "Sở GD&ĐT • Grammar"
                    ),
                    QuizQuestion(
                        prompt = "[Sở GD&ĐT Lớp $grade] Điền mạo từ phù hợp: He wants to become ___ engineer.",
                        type = QuestionType.SHORT_ANSWER.name,
                        options = emptyList(),
                        correctAnswer = "an",
                        explanation = "'engineer' bắt đầu bằng nguyên âm /e/ nên dùng 'an'.",
                        lessonTag = "Sở GD&ĐT • Articles"
                    )
                )
            )
        )
    }

    fun decksForGrade(grade: Int): List<FlashcardDeck> = listOf(
        FlashcardDeck(
            id = "deck_math_g$grade",
            title = "Công thức Toán Lớp $grade",
            subject = "Toán Học",
            description = "Các công thức trọng tâm cần nhớ nhanh.",
            cards = if (grade >= 11) listOf(
                FlashcardItem("(sin x)' = ?", "cos x", "Đạo hàm lượng giác"),
                FlashcardItem("(cos x)' = ?", "-sin x", "Lưu ý dấu trừ"),
                FlashcardItem("(ln |x|)' = ?", "1 / x", "Điều kiện x ≠ 0"),
                FlashcardItem("∫ xⁿ dx = ?", "xⁿ⁺¹/(n+1) + C", "n ≠ -1")
            ) else listOf(
                FlashcardItem("Hằng đẳng thức (a + b)²", "a² + 2ab + b²", "Bình phương của tổng"),
                FlashcardItem("Hằng đẳng thức a² - b²", "(a - b)(a + b)", "Hiệu hai bình phương"),
                FlashcardItem("Diện tích hình tròn", "S = π · r²", "r là bán kính"),
                FlashcardItem("Định lý Pythagore", "a² + b² = c²", "Tam giác vuông")
            )
        ),
        FlashcardDeck(
            id = "deck_bio_g$grade",
            title = "Thuật ngữ Sinh Học Lớp $grade",
            subject = "Sinh Học",
            description = "Ghi nhớ nhanh tế bào, DNA và hệ sinh thái.",
            cards = listOf(
                FlashcardItem("Ti thể", "Tạo năng lượng ATP qua hô hấp tế bào", "Nhà máy năng lượng"),
                FlashcardItem("Lục lạp", "Thực hiện quang hợp ở thực vật", "Chứa diệp lục"),
                FlashcardItem("DNA", "Lưu giữ và truyền đạt thông tin di truyền", "4 loại Nu: A, T, G, C")
            )
        ),
        FlashcardDeck(
            id = "deck_cs_g$grade",
            title = "Từ khóa Tin Học Lớp $grade",
            subject = "Tin Học",
            description = "Đơn vị dữ liệu, phần cứng & lập trình.",
            cards = listOf(
                FlashcardItem("1 Byte = ?", "8 bit", "Đơn vị lưu trữ cơ bản"),
                FlashcardItem("CPU", "Bộ xử lý trung tâm của máy tính", "Điều khiển & tính toán"),
                FlashcardItem("Thuật toán", "Dãy hữu hạn bước rõ ràng để giải bài toán", "Algorithm")
            )
        ),
        FlashcardDeck(
            id = "deck_eng_g$grade",
            title = "Từ vựng & Cụm từ Tiếng Anh Lớp $grade",
            subject = "Tiếng Anh",
            description = "Ôn nhanh trước giờ kiểm tra.",
            cards = listOf(
                FlashcardItem("take into account", "Xem xét, cân nhắc", "= consider"),
                FlashcardItem("come up with", "Nghĩ ra ý tưởng", "Phrasal verb hay gặp"),
                FlashcardItem("put off", "Trì hoãn", "= postpone")
            )
        )
    )

    fun externalResourcesForGrade(grade: Int): List<ExternalBankResource> = listOf(
        ExternalBankResource(
            id = "vj_math_g$grade",
            title = "Đề kiểm tra Toán Học Lớp $grade (Có lời giải)",
            provider = "VietJack",
            subject = "Toán Học",
            level = "Lớp $grade",
            description = "Đề giữa kỳ, cuối kỳ và trắc nghiệm theo chương Toán Lớp $grade.",
            url = "https://khoahoc.vietjack.com/thi-online/lop-$grade"
        ),
        ExternalBankResource(
            id = "vj_phys_g$grade",
            title = "Trắc nghiệm & Đề thi Vật Lý Lớp $grade",
            provider = "VietJack",
            subject = "Vật Lý",
            level = "Lớp $grade",
            description = "Ngân hàng câu hỏi Vật Lý bám sát sách giáo khoa Lớp $grade.",
            url = "https://khoahoc.vietjack.com/thi-online/lop-$grade"
        ),
        ExternalBankResource(
            id = "lg_chem_g$grade",
            title = "Chuyên đề & Đề kiểm tra Hoá Học Lớp $grade",
            provider = "Loigiaihay",
            subject = "Hoá Học",
            level = "Lớp $grade",
            description = "Bài tập SGK, SBT và đề 15 phút, 1 tiết Hoá Học Lớp $grade.",
            url = "https://loigiaihay.com/"
        ),
        ExternalBankResource(
            id = "vj_bio_g$grade",
            title = "Trắc nghiệm Sinh Học Lớp $grade",
            provider = "VietJack",
            subject = "Sinh Học",
            level = "Lớp $grade",
            description = "Bộ câu hỏi Sinh Học theo từng bài học của Lớp $grade.",
            url = "https://khoahoc.vietjack.com/thi-online/lop-$grade"
        ),
        ExternalBankResource(
            id = "vj_hist_g$grade",
            title = "Đề cương & Trắc nghiệm Lịch Sử Lớp $grade",
            provider = "VietJack",
            subject = "Lịch Sử",
            level = "Lớp $grade",
            description = "Tổng hợp mốc thời gian và đề trắc nghiệm Lịch Sử Lớp $grade.",
            url = "https://khoahoc.vietjack.com/thi-online/lop-$grade"
        ),
        ExternalBankResource(
            id = "sd_cs_g$grade",
            title = "Tài liệu & Đề thi Tin Học Lớp $grade",
            provider = "Studocu",
            subject = "Tin Học",
            level = "Lớp $grade",
            description = "Đề cương ôn tập, bài tập lập trình và đề thi Tin Học Lớp $grade.",
            url = "https://www.studocu.com/vn"
        ),
        ExternalBankResource(
            id = "az_all_g$grade",
            title = "Kho đề luyện trực tuyến Azota Lớp $grade",
            provider = "Azota",
            subject = "Tổng hợp",
            level = "Lớp $grade",
            description = "Truy cập đề kiểm tra bấm giờ đầy đủ 7 môn Lớp $grade.",
            url = "https://azota.vn/vi/kho-de"
        ),
        ExternalBankResource(
            id = "ts_eng_g$grade",
            title = "Đề thi thử Tiếng Anh Lớp $grade & Đáp án",
            provider = "Tuyensinh247",
            subject = "Tiếng Anh",
            level = "Lớp $grade",
            description = "Tuyển tập đề kiểm tra và luyện đề Tiếng Anh Lớp $grade.",
            url = "https://tuyensinh247.com/"
        ),
        ExternalBankResource(
            id = "sogd_bank_g$grade",
            title = "Ngân hàng đề thi các Sở GD&ĐT Lớp $grade",
            provider = "Sở GD&ĐT",
            subject = "Tổng hợp",
            level = "Lớp $grade",
            description = "Tổng hợp đề khảo sát, giữa kỳ, cuối kỳ và thi thử các Sở GD&ĐT Lớp $grade.",
            url = "https://thuvienhoclieu.com/"
        )
    )

    // Defaults kept for convenience
    val builtInStudySets: List<StudySet> get() = studySetsForGrade(12)
    val builtInDecks: List<FlashcardDeck> get() = decksForGrade(12)
    val externalBankResources: List<ExternalBankResource> get() = externalResourcesForGrade(12)
}
