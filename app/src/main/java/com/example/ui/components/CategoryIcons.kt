package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BakeryDining
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Chair
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.ElectricalServices
import androidx.compose.material.icons.rounded.Festival
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.Grass
import androidx.compose.material.icons.rounded.Hardware
import androidx.compose.material.icons.rounded.Icecream
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalLaundryService
import androidx.compose.material.icons.rounded.LocalPharmacy
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Plumbing
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.SetMeal
import androidx.compose.material.icons.rounded.ShoppingBasket
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Yard
import androidx.compose.ui.graphics.vector.ImageVector

fun categoryIcon(iconKey: String): ImageVector = when (iconKey) {
    "grocery" -> Icons.Rounded.ShoppingBasket
    "pharmacy" -> Icons.Rounded.LocalPharmacy
    "clothing" -> Icons.Rounded.Checkroom
    "shoes" -> Icons.Rounded.Category
    "cosmetics" -> Icons.Rounded.Spa
    "electronics" -> Icons.Rounded.ElectricalServices
    "mobile" -> Icons.Rounded.Smartphone
    "computer" -> Icons.Rounded.Computer
    "hardware" -> Icons.Rounded.Hardware
    "sanitary" -> Icons.Rounded.Plumbing
    "furniture" -> Icons.Rounded.Chair
    "stationery" -> Icons.Rounded.MenuBook
    "restaurant" -> Icons.Rounded.Restaurant
    "tea" -> Icons.Rounded.LocalCafe
    "bakery" -> Icons.Rounded.BakeryDining
    "fish" -> Icons.Rounded.SetMeal
    "meat" -> Icons.Rounded.Icecream
    "vegetables" -> Icons.Rounded.Grass
    "rice" -> Icons.Rounded.Grain
    "poultry" -> Icons.Rounded.Pets
    "fertilizer" -> Icons.Rounded.Yard
    "tailoring" -> Icons.Rounded.ContentCut
    "salon" -> Icons.Rounded.AutoAwesome
    "laundry" -> Icons.Rounded.LocalLaundryService
    "auto_parts" -> Icons.Rounded.DirectionsCar
    "workshop" -> Icons.Rounded.Build
    "banking" -> Icons.Rounded.AccountBalanceWallet
    "jewellery" -> Icons.Rounded.Diamond
    "crockery" -> Icons.Rounded.Kitchen
    "decorator" -> Icons.Rounded.Festival
    "printing" -> Icons.Rounded.Print
    "other" -> Icons.Rounded.Storefront
    else -> Icons.Rounded.Storefront
}
