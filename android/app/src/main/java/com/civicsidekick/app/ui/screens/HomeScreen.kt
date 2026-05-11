package com.civicsidekick.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MapPin
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.civicsidekick.app.data.model.Bill
import com.civicsidekick.app.data.model.Representative
import com.civicsidekick.app.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    address: String,
    reps: List<Representative>,
    recentBills: List<Bill>,
    trackedBillIds: Set<String>,
    onNavigateBrowse: () -> Unit,
    onRepClick: (Representative) -> Unit,
    onToggleTrack: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Greeting
        item {
            Column(modifier = Modifier.padding(bottom = 4.dp)) {
                Text(
                    text = if (reps.isNotEmpty()) "Welcome, Neighbor" else "Welcome",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Primary
                )
                Text(
                    text = "Stay informed on the issues that matter to you.",
                    fontSize = 13.sp,
                    color = NeutralLighter
                )
                if (address.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .background(
                                color = Primary.copy(alpha = 0.08f),
                                shape = RoundedCornerShape(20.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            Icons.Default.MapPin,
                            contentDescription = null,
                            tint = Primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(address, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = Primary)
                    }
                }
            }
        }

        // Your Representatives section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Your Representatives",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Neutral
                )
                TextButton(onClick = onNavigateBrowse) {
                    Text("View all", color = Primary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                }
            }
        }

        if (reps.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Enter your address on Settings to see your reps.", color = NeutralLighter)
                    }
                }
            }
        } else {
            items(reps.take(2)) { rep ->
                RepCard(rep = rep, onClick = { onRepClick(rep) })
            }
        }

        // Recent Bills section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Recent Bills",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Neutral
                )
                TextButton(onClick = onNavigateBrowse) {
                    Text("Browse all", color = Primary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                }
            }
        }

        if (recentBills.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No bills loaded yet.", color = NeutralLighter)
                    }
                }
            }
        } else {
            items(recentBills) { bill ->
                BillMiniCard(
                    bill = bill,
                    isTracked = trackedBillIds.contains(bill.id),
                    onToggleTrack = { onToggleTrack(bill.id) }
                )
            }
        }

        // Stats row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatCard(label = "Tracked", value = trackedBillIds.size.toString())
                StatCard(label = "Updates", value = if (trackedBillIds.isNotEmpty()) "${minOf(trackedBillIds.size, 3)}" else "0")
                StatCard(label = "My Reps", value = reps.size.toString())
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun RepCard(rep: Representative, onClick: () -> Unit) {
    val partyColor = if (rep.party == "Republican") RepublicanRed else DemocratBlue
    val hasImage = rep.imageUrl.isNotBlank()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Avatar
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(partyColor),
                contentAlignment = Alignment.Center
            ) {
                if (hasImage) {
                    AsyncImage(
                        model = rep.imageUrl,
                        contentDescription = rep.name,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Text(
                        rep.name.first().uppercase(),
                        color = SurfaceWhite,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    )
                }
            }

            Spacer(Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(rep.name, fontWeight = FontWeight.SemiBold, color = Primary, fontSize = 15.sp)
                Text("${rep.chamber} - ${rep.party}", color = NeutralLighter, fontSize = 12.sp)
                Text(
                    "${rep.state}${if (rep.district.isNotBlank()) " - District ${rep.district}" else ""}",
                    color = NeutralLight,
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
private fun BillMiniCard(bill: Bill, isTracked: Boolean, onToggleTrack: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Status dot
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(
                        when (bill.status.lowercase()) {
                            "introduced" -> NeutralLighter
                            "hearing" -> Warning
                            "passed house", "passed senate" -> Secondary
                            "enacted" -> Success
                            else -> NeutralLighter
                        }
                    )
            )

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(bill.id, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = NeutralLighter)
                Text(
                    bill.title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Neutral,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(bill.status, fontSize = 11.sp, color = NeutralLighter)
            }

            // Track button
            FilledTonalIconButton(
                onClick = onToggleTrack,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = if (isTracked) Secondary.copy(alpha = 0.15f) else NeutralLightest.copy(alpha = 0.5f)
                )
            ) {
                Text(
                    if (isTracked) "✓" else "+",
                    color = if (isTracked) Secondary else NeutralLighter,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String) {
    Card(
        modifier = Modifier.weight(1f),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        shape = RoundedCornerShape(8.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Primary)
            Text(label, fontSize = 11.sp, color = NeutralLighter)
        }
    }
}
