package com.qubartech.campusly.feature.faculty.presentation

import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.compose.ui.tooling.preview.Preview
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
import com.qubartech.campusly.core.model.FacultyProfile
import com.qubartech.campusly.core.ui.theme.BrandIndigo
import com.qubartech.campusly.core.ui.theme.BrandViolet
import com.qubartech.campusly.core.ui.theme.CampuslyTheme
import com.qubartech.campusly.feature.faculty.domain.DiuEmployeeType

@Composable
fun FacultyScreen(
    state: FacultyUiState,
    onFacultyClick: (String) -> Unit,
    onCloseDetails: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onTypeSelected: (DiuEmployeeType) -> Unit,
    onDepartmentSelected: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val selected = state.selectedFaculty
    AnimatedContent(targetState = selected != null, label = "faculty_detail") { showDetail ->
        if (showDetail && selected != null) {
            FacultyDetails(profile = selected, onBack = onCloseDetails, modifier = modifier)
        } else {
            FacultyList(
                state = state,
                onFacultyClick = onFacultyClick,
                onSearchQueryChange = onSearchQueryChange,
                onTypeSelected = onTypeSelected,
                onDepartmentSelected = onDepartmentSelected,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun FacultyList(
    state: FacultyUiState,
    onFacultyClick: (String) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onTypeSelected: (DiuEmployeeType) -> Unit,
    onDepartmentSelected: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val campusDepartments = listOf(
        "CSE" to "Department of CSE",
        "EEE" to "Department of EEE",
        "Civil" to "Department of Civil Engineering\r\n",
        "BBA" to "Department of Business Administration",
        "English" to "Department of English",
        "BMB" to "Department of Biochemistry and Molecular Biology",
        "Law" to "Department of Law",
        "Pharmacy" to "Department of Pharmacy",
        "Sociology" to "Department of Sociology",
        "Political Science" to "Department of Political Science",
        "Economics" to "Department of Economics",
        "Microbiology" to "Department of Microbiology",
        "Development Studies" to "Department of  Development Studies"
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        item(key = "search") {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onSearchQueryChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search by name...", style = MaterialTheme.typography.bodyMedium) },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = "Search")
                },
                trailingIcon = {
                    AnimatedVisibility(visible = state.searchQuery.isNotBlank(), enter = fadeIn(), exit = fadeOut()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                shape = MaterialTheme.shapes.large,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = BrandIndigo,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                )
            )
        }

        if (state.isSearching) {
            item(key = "search_progress") {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().height(2.dp),
                    color = BrandIndigo,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }
        }

        item(key = "type_filters") {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(DiuEmployeeType.entries.toTypedArray()) { type ->
                    FilterChip(
                        selected = state.selectedType == type,
                        onClick = {
                            if (state.selectedType != type) {
                                onTypeSelected(type)
                            }
                        },
                        label = { Text(type.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BrandIndigo.copy(alpha = 0.15f),
                            selectedLabelColor = BrandIndigo
                        )
                    )
                }
            }
        }

        if (state.selectedType == DiuEmployeeType.FACULTY) {
            item(key = "department_filters") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    item {
                        FilterChip(
                            selected = state.selectedDepartment == null,
                            onClick = { onDepartmentSelected(null) },
                            label = { Text("All") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BrandIndigo.copy(alpha = 0.15f),
                                selectedLabelColor = BrandIndigo
                            )
                        )
                    }
                    items(campusDepartments) { dept ->
                        FilterChip(
                            selected = state.selectedDepartment == dept.second,
                            onClick = {
                                if (state.selectedDepartment != dept.second) {
                                    onDepartmentSelected(dept.second)
                                }
                            },
                            label = { Text(dept.first) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BrandIndigo.copy(alpha = 0.15f),
                                selectedLabelColor = BrandIndigo
                            )
                        )
                    }
                }
            }
        }

        when {
            state.isLoading || state.isSearching -> {
                item(key = "loading") {
                    Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = BrandIndigo)
                    }
                }
            }
            state.facultyList.isEmpty() && state.searchQuery.isBlank() && state.selectedDepartment == null -> {
                item(key = "empty_hint") {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
                            Text("No ${state.selectedType.label.lowercase()} available", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            state.facultyList.isEmpty() -> {
                item(key = "no_results") {
                    Box(Modifier.fillMaxWidth().padding(vertical = 32.dp), contentAlignment = Alignment.Center) {
                        Text("No ${state.selectedType.label.lowercase()} found.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            else -> {
                items(state.facultyList, key = { it.id }) { faculty ->
                    FacultyListCard(profile = faculty, onOpen = { onFacultyClick(faculty.id) })
                }
            }
        }

        item(key = "bottom_space") { Spacer(Modifier.height(8.dp)) }
    }
}

@Composable
private fun FacultyHeroBanner() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(Brush.linearGradient(listOf(Color(0xFF0369A1), Color(0xFF0891B2), BrandIndigo)))
            .padding(20.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Faculty Directory",
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White
            )
            Text(
                text = "Search and contact DIU faculty directly",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.85f)
            )
        }
    }
}

@Composable
private fun FacultyListCard(
    profile: FacultyProfile,
    onOpen: () -> Unit
) {
    val context = LocalContext.current
    ElevatedCard(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.elevatedCardElevation(1.dp),
        modifier = Modifier.fillMaxWidth().clickable { onOpen() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FacultyAvatar(name = profile.name, photoUrl = profile.profilePhotoUrl, size = 72)

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = profile.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = profile.designation.ifBlank { "Faculty" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium
                )
                if (profile.department.isNotBlank()) {
                    Text(
                        text = profile.department,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (profile.phone.isNotBlank() || profile.email.isNotBlank()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (profile.phone.isNotBlank()) {
                        IconButton(
                            onClick = {
                                context.startActivity(Intent(Intent.ACTION_DIAL, "tel:${profile.phone}".toUri()))
                            },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondaryContainer)
                                .size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Call,
                                contentDescription = "Call",
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (profile.email.isNotBlank()) {
                        IconButton(
                            onClick = {
                                context.startActivity(Intent(Intent.ACTION_SENDTO, "mailto:${profile.email}".toUri()))
                            },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondaryContainer)
                                .size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Email,
                                contentDescription = "Email",
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FacultyAvatar(name: String, photoUrl: String, size: Int, modifier: Modifier = Modifier) {
    val sizeDp = size.dp
    if (photoUrl.isNotBlank()) {
        SubcomposeAsyncImage(
            model = photoUrl,
            contentDescription = "Photo of $name",
            contentScale = ContentScale.Crop,
            modifier = modifier.size(sizeDp).clip(CircleShape),
            loading = { AvatarFallback(name = name, size = size) },
            error = { AvatarFallback(name = name, size = size) }
        )
    } else {
        AvatarFallback(name = name, size = size, modifier = modifier)
    }
}

@Composable
private fun AvatarFallback(name: String, size: Int, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(BrandIndigo, BrandViolet))),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = name.firstOrNull()?.uppercase() ?: "?",
            style = if (size >= 56) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
            color = Color.White,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun FacultyActionButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.size(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun FacultyDetails(
    profile: FacultyProfile,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .background(Brush.linearGradient(listOf(BrandIndigo, BrandViolet)))
                    .padding(20.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    FacultyAvatar(name = profile.name, photoUrl = profile.profilePhotoUrl, size = 64)
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(profile.name, style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
                        if (profile.designation.isNotBlank()) {
                            Text(profile.designation, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(0.9f), fontWeight = FontWeight.Medium)
                        }
                        if (profile.department.isNotBlank()) {
                            Text(profile.department, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(0.75f))
                        }
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (profile.phone.isNotBlank()) {
                    FacultyActionButton(
                        icon = Icons.Rounded.Call, label = "Call",
                        modifier = Modifier.weight(1f),
                        onClick = { context.startActivity(Intent(Intent.ACTION_DIAL, "tel:${profile.phone}".toUri())) }
                    )
                }
                if (profile.email.isNotBlank()) {
                    FacultyActionButton(
                        icon = Icons.Rounded.Email, label = "Email",
                        modifier = Modifier.weight(1f),
                        onClick = { context.startActivity(Intent(Intent.ACTION_SENDTO, "mailto:${profile.email}".toUri())) }
                    )
                }
                if (profile.profileUrl.isNotBlank()) {
                    FacultyActionButton(
                        icon = Icons.Rounded.Language, label = "Profile",
                        modifier = Modifier.weight(1f),
                        onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, profile.profileUrl.toUri())) }
                    )
                }
            }
        }

        if (profile.biography.isNotBlank()) {
            item {
                ElevatedCard(shape = MaterialTheme.shapes.medium, elevation = CardDefaults.elevatedCardElevation(1.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("About", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                        Text(profile.biography, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        if (profile.personalInformation.isNotEmpty()) {
            item { ProfileSection("Personal Information", profile.personalInformation.map { "${it.key}: ${it.value}" }) }
        }
        if (profile.education.isNotEmpty()) {
            item { ProfileSection("Education", profile.education) }
        }
        if (profile.researchInterests.isNotEmpty()) {
            item { ProfileSection("Research Interests", profile.researchInterests) }
        }
        if (profile.publications.isNotEmpty()) {
            item { ProfileSection("Selected Publications", profile.publications) }
        }

        // Contact info section when available
        if (profile.email.isNotBlank() || profile.phone.isNotBlank()) {
            item {
                val contactItems = buildList {
                    if (profile.email.isNotBlank()) add("Email: ${profile.email}")
                    if (profile.phone.isNotBlank()) add("Phone: ${profile.phone}")
                    if (profile.officeRoom.isNotBlank()) add("Office: Room ${profile.officeRoom}")
                }
                ProfileSection("Contact Information", contactItems)
            }
        }

        item { Spacer(Modifier.height(8.dp)) }
    }
}

@Composable
private fun ProfileSection(title: String, items: List<String>) {
    ElevatedCard(shape = MaterialTheme.shapes.medium, elevation = CardDefaults.elevatedCardElevation(1.dp)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            items.forEach { line ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("•", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                    Text(line, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 892)
@Composable
private fun FacultyListPreview() {
    CampuslyTheme {
        FacultyScreen(
            state = FacultyUiState(
                isLoading = false,
                facultyList = listOf(
                    FacultyProfile(
                        id = "f001",
                        name = "Dr. Md. Abul Hasanath",
                        designation = "Professor",
                        department = "Department of CSE",
                        email = "md.abulhasanath@diu.edu.bd",
                        phone = "+8801712345678",
                        officeRoom = "AB4-512",
                        profileUrl = "https://profile.diu.ac/md.abulhasanath#PersonalInformation",
                        biography = "Professor focusing on data science and educational systems.",
                        personalInformation = mapOf("Joining Date" to "2005-09-01"),
                        education = listOf("PhD in Computer Science"),
                        researchInterests = listOf("Machine Learning"),
                        publications = listOf("Learning Analytics for OBE (2025)")
                    )
                )
            ),
            onFacultyClick = {},
            onCloseDetails = {},
            onSearchQueryChange = {},
            onTypeSelected = {},
            onDepartmentSelected = {}
        )
    }
}
