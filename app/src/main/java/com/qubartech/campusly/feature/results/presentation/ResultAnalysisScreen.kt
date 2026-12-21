package com.qubartech.campusly.feature.results.presentation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qubartech.campusly.core.ui.theme.*

// ═════════════════════════════════════════════════════════════════════════════
// Data Models (matching backend JSON structure)
// ═════════════════════════════════════════════════════════════════════════════

data class CourseMarks(
    val contiTotal: String = "0",
    val finalTotal: String = "0",
    val courseTotal: String = "0",
    val letterGrade: String = "",
    val gradePoint: String = "0.00"
)

data class AllocatedCourse(
    val name: String = "",
    val code: String = "",
    val credit: String = "0",
    val totalMark: String = "100",
    val marks: CourseMarks = CourseMarks()
)

data class SemesterResult(
    val semester: String = "",
    val totalSubject: String = "0",
    val totalCredit: String = "0",
    val totalSemesterGpa: Double = 0.0,
    val averageGrade: String = "",
    val semesterResult: String = "",
    val allocatedCourses: List<AllocatedCourse> = emptyList()
)

// ═════════════════════════════════════════════════════════════════════════════
// Screen
// ═════════════════════════════════════════════════════════════════════════════

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultAnalysisScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    semesters: List<SemesterResult> = sampleSemesters(),
    studentName: String = "S.M. Rafi",
    department: String = "Computer Science & Engineering",
    overallCgpa: Float = 0f
) {
    // Compute overall CGPA from semesters if not provided
    val computedCgpa = remember(semesters) {
        if (overallCgpa > 0f) overallCgpa
        else {
            val validSemesters = semesters.filter { it.totalSemesterGpa > 0 }
            if (validSemesters.isEmpty()) 0f
            else {
                var totalWeightedGpa = 0.0
                var totalCredits = 0
                validSemesters.forEach { sem ->
                    val credits = sem.totalCredit.toIntOrNull() ?: 0
                    totalWeightedGpa += sem.totalSemesterGpa * credits
                    totalCredits += credits
                }
                if (totalCredits > 0) (totalWeightedGpa / totalCredits).toFloat() else 0f
            }
        }
    }

    val totalCredits = remember(semesters) {
        semesters.sumOf { it.totalCredit.toIntOrNull() ?: 0 }
    }

    val totalCourses = remember(semesters) {
        semesters.sumOf { it.allocatedCourses.size }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Result Analysis",
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = ManropeFamily),
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // ── Hero Summary Card ─────────────────────────────────────────
            item {
                ResultHeroCard(
                    studentName = studentName,
                    department = department,
                    cgpa = computedCgpa,
                    totalCredits = totalCredits,
                    totalCourses = totalCourses,
                    totalSemesters = semesters.size
                )
            }

            // ── Semester Cards ────────────────────────────────────────────
            items(semesters) { semester ->
                SemesterCard(semester)
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

// ═════════════════════════════════════════════════════════════════════════════
// Result Hero Card
// ═════════════════════════════════════════════════════════════════════════════
@Composable
private fun ResultHeroCard(
    studentName: String,
    department: String,
    cgpa: Float,
    totalCredits: Int,
    totalCourses: Int,
    totalSemesters: Int
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(StitchPrimary, StitchPrimaryContainer)
                    ),
                    shape = RoundedCornerShape(24.dp)
                )
                .padding(24.dp)
        ) {
            Column {
                Text(
                    text = studentName,
                    style = MaterialTheme.typography.headlineSmall.copy(fontFamily = ManropeFamily),
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = department,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.75f)
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Cumulative GPA
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = if (cgpa > 0f) "%.2f".format(cgpa) else "—",
                        style = MaterialTheme.typography.headlineLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = " / 4.00 CGPA",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.6f),
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Stats row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatChip(label = "Semesters", value = "$totalSemesters", modifier = Modifier.weight(1f))
                    StatChip(label = "Credits", value = "$totalCredits", modifier = Modifier.weight(1f))
                    StatChip(label = "Courses", value = "$totalCourses", modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun StatChip(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color.White.copy(alpha = 0.12f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.6f)
            )
        }
    }
}

// ═════════════════════════════════════════════════════════════════════════════
// Semester Card (expandable)
// ═════════════════════════════════════════════════════════════════════════════
@Composable
private fun SemesterCard(semester: SemesterResult) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            // Header — Semester title + GPA
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Semester ${semester.semester}",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = ManropeFamily),
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "${semester.totalCredit} Credits",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = semester.semesterResult,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (semester.semesterResult == "Passed")
                                MaterialTheme.colorScheme.tertiary
                            else
                                MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // GPA badge
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = gpaColor(semester.totalSemesterGpa).copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = "%.2f".format(semester.totalSemesterGpa),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelLarge,
                            color = gpaColor(semester.totalSemesterGpa),
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (expanded) "Collapse" else "Expand",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Expanded course list
            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 16.dp)) {
                    // Column headers
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "COURSE",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "CR",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.width(28.dp)
                        )
                        Text(
                            text = "TOTAL",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.width(44.dp)
                        )
                        Text(
                            text = "GRADE",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.width(48.dp)
                        )
                    }

                    // Divider (ghost border style)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    semester.allocatedCourses.forEachIndexed { index, course ->
                        CourseRow(
                            course = course,
                            isEven = index % 2 == 0
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CourseRow(course: AllocatedCourse, isEven: Boolean) {
    val bgColor = if (isEven)
        MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.5f)
    else
        Color.Transparent

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = course.name,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium,
                maxLines = 2
            )
            Text(
                text = course.code,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = course.credit,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.width(28.dp)
        )
        Text(
            text = course.marks.courseTotal,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.width(44.dp)
        )
        // Grade badge
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = gradeColor(course.marks.letterGrade).copy(alpha = 0.1f),
            modifier = Modifier.width(48.dp)
        ) {
            Text(
                text = course.marks.letterGrade,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                style = MaterialTheme.typography.labelSmall,
                color = gradeColor(course.marks.letterGrade),
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// ═════════════════════════════════════════════════════════════════════════════
// Color helpers
// ═════════════════════════════════════════════════════════════════════════════
@Composable
private fun gpaColor(gpa: Double): Color {
    return when {
        gpa >= 3.9 -> StitchTertiary
        gpa >= 3.5 -> StitchPrimary
        gpa >= 3.0 -> Color(0xFFB8860B) // dark goldenrod
        else -> ErrorRed
    }
}

@Composable
private fun gradeColor(grade: String): Color {
    return when {
        grade.startsWith("A+") -> StitchTertiary
        grade.startsWith("A") -> StitchPrimary
        grade.startsWith("B+") -> Color(0xFFB8860B)
        grade.startsWith("B") -> Color(0xFFCD853F)
        else -> ErrorRed
    }
}

// ═════════════════════════════════════════════════════════════════════════════
// Sample data (from user-provided JSON)
// ═════════════════════════════════════════════════════════════════════════════
private fun sampleSemesters(): List<SemesterResult> = listOf(
    SemesterResult(
        semester = "2",
        totalSubject = "6",
        totalCredit = "14",
        totalSemesterGpa = 3.89,
        averageGrade = "A",
        semesterResult = "Passed",
        allocatedCourses = listOf(
            AllocatedCourse("Structured Programming", "CSE-103", "3", "100", CourseMarks("46", "40", "86", "A+", "4.00")),
            AllocatedCourse("Structured Programming Lab", "CSE-104", "1", "50", CourseMarks("0", "45", "45", "A+", "4.00")),
            AllocatedCourse("Physics-II", "PHY-103", "3", "100", CourseMarks("42", "48", "90", "A+", "4.00")),
            AllocatedCourse("Physics-II Lab", "PHY-104", "1", "50", CourseMarks("0", "41", "41", "A+", "4.00")),
            AllocatedCourse("Basic English", "ENG-101", "3", "100", CourseMarks("38", "42", "80", "A+", "4.00")),
            AllocatedCourse("Linear Algebra & Co-ordinate Geometry", "MATH-101", "3", "100", CourseMarks("31", "41", "72", "A-", "3.50"))
        )
    ),
    SemesterResult(
        semester = "3",
        totalSubject = "6",
        totalCredit = "14",
        totalSemesterGpa = 3.95,
        averageGrade = "A",
        semesterResult = "Passed",
        allocatedCourses = listOf(
            AllocatedCourse("Digital Systems", "CSE-105", "3", "100", CourseMarks("46", "42", "88", "A+", "4.00")),
            AllocatedCourse("Digital Systems Lab", "CSE-106", "1", "50", CourseMarks("0", "42", "42", "A+", "4.00")),
            AllocatedCourse("Chemistry", "CHEM-101", "3", "100", CourseMarks("43", "42", "85", "A+", "4.00")),
            AllocatedCourse("Chemistry Lab", "CHEM-102", "1", "50", CourseMarks("0", "43", "43", "A+", "4.00")),
            AllocatedCourse("Communicative English", "ENG-102", "3", "100", CourseMarks("40", "35", "75", "A", "3.75")),
            AllocatedCourse("Differential and Integral Calculus", "MATH-102", "3", "100", CourseMarks("47", "48", "95", "A+", "4.00"))
        )
    ),
    SemesterResult(
        semester = "4",
        totalSubject = "5",
        totalCredit = "13",
        totalSemesterGpa = 3.96,
        averageGrade = "A",
        semesterResult = "Passed",
        allocatedCourses = listOf(
            AllocatedCourse("Discrete Mathematics", "CSE-201", "3", "100", CourseMarks("42", "44", "86", "A+", "4.00")),
            AllocatedCourse("Electrical Circuits", "EEE-201", "3", "100", CourseMarks("41", "41", "82", "A+", "4.00")),
            AllocatedCourse("Electrical Circuits Lab", "EEE-202", "1", "50", CourseMarks("0", "36", "36", "A-", "3.50")),
            AllocatedCourse("Principles of Economics", "GED-201", "3", "100", CourseMarks("45", "40", "85", "A+", "4.00")),
            AllocatedCourse("Statistical Methods & Probability", "MATH-201", "3", "100", CourseMarks("49", "48", "97", "A+", "4.00"))
        )
    ),
    SemesterResult(
        semester = "5",
        totalSubject = "5",
        totalCredit = "11",
        totalSemesterGpa = 4.00,
        averageGrade = "A+",
        semesterResult = "Passed",
        allocatedCourses = listOf(
            AllocatedCourse("Electronic Devices & Circuits", "CSE-203", "3", "100", CourseMarks("40", "44", "84", "A+", "4.00")),
            AllocatedCourse("Electronic Devices & Circuits Lab", "CSE-204", "1", "50", CourseMarks("0", "44", "44", "A+", "4.00")),
            AllocatedCourse("Data Structures", "CSE-205", "3", "100", CourseMarks("42", "49", "91", "A+", "4.00")),
            AllocatedCourse("Data Structures Lab", "CSE-206", "1", "50", CourseMarks("0", "42", "42", "A+", "4.00")),
            AllocatedCourse("Differential Equations & Vector Analysis", "MATH-202", "3", "100", CourseMarks("44", "41", "85", "A+", "4.00"))
        )
    ),
    SemesterResult(
        semester = "6",
        totalSubject = "5",
        totalCredit = "13",
        totalSemesterGpa = 3.83,
        averageGrade = "A",
        semesterResult = "Passed",
        allocatedCourses = listOf(
            AllocatedCourse("Object Oriented Programming", "CSE-207", "3", "100", CourseMarks("44", "36", "80", "A+", "4.00")),
            AllocatedCourse("Object Oriented Programming Lab", "CSE-208", "1", "50", CourseMarks("0", "47", "47", "A+", "4.00")),
            AllocatedCourse("Computer Organization & Architecture", "CSE-209", "3", "100", CourseMarks("46", "40", "86", "A+", "4.00")),
            AllocatedCourse("Principles of Management", "GED-202", "3", "100", CourseMarks("42", "38", "80", "A+", "4.00")),
            AllocatedCourse("Complex Variables and Transforms", "MATH-203", "3", "100", CourseMarks("33", "32", "65", "B+", "3.25"))
        )
    ),
    SemesterResult(
        semester = "7",
        totalSubject = "6",
        totalCredit = "14",
        totalSemesterGpa = 4.00,
        averageGrade = "A+",
        semesterResult = "Passed",
        allocatedCourses = listOf(
            AllocatedCourse("Algorithm Design & Analysis", "CSE-301", "3", "100", CourseMarks("43", "40", "83", "A+", "4.00")),
            AllocatedCourse("Algorithm Design & Analysis Lab", "CSE-302", "1", "50", CourseMarks("0", "41", "41", "A+", "4.00")),
            AllocatedCourse("Numerical Analysis", "CSE-303", "3", "100", CourseMarks("40", "42", "82", "A+", "4.00")),
            AllocatedCourse("Numerical Analysis Lab", "CSE-304", "1", "50", CourseMarks("0", "40", "40", "A+", "4.00")),
            AllocatedCourse("Data & Telecommunication", "EEE-301", "3", "100", CourseMarks("43", "42", "85", "A+", "4.00")),
            AllocatedCourse("Law & Ethics in Engineering Practice", "GED-301", "3", "100", CourseMarks("41", "39", "80", "A+", "4.00"))
        )
    ),
    SemesterResult(
        semester = "8",
        totalSubject = "5",
        totalCredit = "11",
        totalSemesterGpa = 3.91,
        averageGrade = "A",
        semesterResult = "Passed",
        allocatedCourses = listOf(
            AllocatedCourse("Microprocessor & Assembly Language", "CSE-305", "3", "100", CourseMarks("40", "44", "84", "A+", "4.00")),
            AllocatedCourse("Microprocessor Lab", "CSE-306", "1", "50", CourseMarks("0", "43", "43", "A+", "4.00")),
            AllocatedCourse("Database Management Systems", "CSE-307", "3", "100", CourseMarks("38", "42", "80", "A+", "4.00")),
            AllocatedCourse("Database Management Systems Lab", "CSE-308", "1", "50", CourseMarks("0", "30", "30", "B", "3.00")),
            AllocatedCourse("System Analysis and Design", "CSE-313", "3", "100", CourseMarks("40", "42", "82", "A+", "4.00"))
        )
    ),
    SemesterResult(
        semester = "9",
        totalSubject = "6",
        totalCredit = "14",
        totalSemesterGpa = 4.00,
        averageGrade = "A+",
        semesterResult = "Passed",
        allocatedCourses = listOf(
            AllocatedCourse("Operating Systems", "CSE-309", "3", "100", CourseMarks("41", "47", "88", "A+", "4.00")),
            AllocatedCourse("Operating Systems Lab", "CSE-310", "1", "50", CourseMarks("0", "41", "41", "A+", "4.00")),
            AllocatedCourse("Computer Networks", "CSE-311", "3", "100", CourseMarks("36", "45", "81", "A+", "4.00")),
            AllocatedCourse("Computer Networks Lab", "CSE-312", "1", "50", CourseMarks("0", "40", "40", "A+", "4.00")),
            AllocatedCourse("Theory of Computing", "CSE-315", "3", "100", CourseMarks("47", "41", "88", "A+", "4.00")),
            AllocatedCourse("Software Engineering", "CSE-317", "3", "100", CourseMarks("41", "44", "85", "A+", "4.00"))
        )
    ),
    SemesterResult(
        semester = "10",
        totalSubject = "6",
        totalCredit = "12",
        totalSemesterGpa = 4.00,
        averageGrade = "A+",
        semesterResult = "Passed",
        allocatedCourses = listOf(
            AllocatedCourse("Compiler Design", "CSE-401", "3", "100", CourseMarks("43", "42", "85", "A+", "4.00")),
            AllocatedCourse("Compiler Design Lab", "CSE-402", "1", "50", CourseMarks("0", "40", "40", "A+", "4.00")),
            AllocatedCourse("Peripherals & Interfacing", "CSE-403", "3", "100", CourseMarks("42", "42", "84", "A+", "4.00")),
            AllocatedCourse("Peripherals & Interfacing Lab", "CSE-404", "1", "50", CourseMarks("0", "42", "42", "A+", "4.00")),
            AllocatedCourse("E-Commerce & Web Engineering", "CSE-409", "3", "100", CourseMarks("45", "37", "82", "A+", "4.00")),
            AllocatedCourse("E-Commerce & Web Engineering Lab", "CSE-410", "1", "50", CourseMarks("0", "40", "40", "A+", "4.00"))
        )
    ),
    SemesterResult(
        semester = "11",
        totalSubject = "5",
        totalCredit = "11",
        totalSemesterGpa = 3.66,
        averageGrade = "A-",
        semesterResult = "Passed",
        allocatedCourses = listOf(
            AllocatedCourse("Computer Graphics & Multimedia", "CSE-405", "3", "100", CourseMarks("47", "43", "90", "A+", "4.00")),
            AllocatedCourse("Computer Graphics & Multimedia Lab", "CSE-406", "1", "50", CourseMarks("0", "49", "49", "A+", "4.00")),
            AllocatedCourse("AI & Neural Networks", "CSE-407", "3", "100", CourseMarks("36", "30", "66", "B+", "3.25")),
            AllocatedCourse("AI & Neural Networks Lab", "CSE-408", "1", "50", CourseMarks("0", "41", "41", "A+", "4.00")),
            AllocatedCourse("Parallel & Distributed Processing", "CSE-411", "3", "100", CourseMarks("35", "29", "64", "B+", "3.25"))
        )
    )
)

@Preview(showBackground = true, widthDp = 412, heightDp = 892)
@Composable
private fun ResultAnalysisScreenPreview() {
    CampuslyTheme {
        ResultAnalysisScreen(onBack = {})
    }
}
