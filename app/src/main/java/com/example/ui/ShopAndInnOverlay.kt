package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.world.HudSnapshot
import com.example.game.world.InnState
import com.example.game.world.RpgCatalog
import com.example.game.world.ShopOfferKind
import com.example.game.world.ShopState
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AshMuted
import com.example.ui.theme.BarkSurface
import com.example.ui.theme.BloodBright
import com.example.ui.theme.IronDark
import com.example.ui.theme.MistOutline
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.ParchmentWhite
import com.example.ui.theme.StealthEmerald

private val ShopGold = Color(0xFFFFD166)
private val ShopTeal = Color(0xFF5CE6F5)

/**
 * Functional JRPG Shop Overlay (Comprar / Vender tabs) wired directly to gold & inventory.
 */
@Composable
fun ShopOverlay(
    shop: ShopState,
    hud: HudSnapshot,
    onBuy: (offerId: String) -> Unit,
    onSellEquip: (equipId: String) -> Unit,
    onSellDrop: (dropId: String) -> Unit,
    onClose: () -> Unit,
) {
    var tab by remember { mutableIntStateOf(0) } // 0 = Comprar, 1 = Vender
    val coins = hud.stats.coins

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid.copy(alpha = 0.72f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            color = BarkSurface.copy(alpha = 0.97f),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.5.dp, AmberGold.copy(alpha = 0.75f)),
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .heightIn(max = 520.dp)
                .testTag("shop_overlay"),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Storefront, contentDescription = null, tint = ShopGold, modifier = Modifier.size(22.dp))
                        Column {
                            Text(
                                text = shop.shopName,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = ParchmentWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = shop.keeperName,
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberGlow,
                            )
                        }
                    }
                    Surface(
                        color = IronDark.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, ShopGold.copy(alpha = 0.65f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(Icons.Default.MonetizationOn, contentDescription = "Ouro", tint = ShopGold, modifier = Modifier.size(16.dp))
                            Text(
                                text = "$coins ouro",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = ShopGold,
                            )
                        }
                    }
                    IconButton(onClick = onClose, modifier = Modifier.testTag("shop_close_button")) {
                        Icon(Icons.Default.Close, contentDescription = "Fechar loja", tint = ParchmentWhite)
                    }
                }

                // Greeting / status message
                Text(
                    text = shop.statusMessage.ifEmpty { "\"${shop.greeting}\"" },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (shop.statusMessage.isNotEmpty()) StealthEmerald else AshMuted,
                    maxLines = 2,
                )

                // Comprar / Vender tabs
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Comprar", "Vender").forEachIndexed { idx, label ->
                        val selected = tab == idx
                        Surface(
                            onClick = { tab = idx },
                            color = if (selected) AmberGold else IronDark.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (selected) AmberGlow else MistOutline.copy(alpha = 0.5f)),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("shop_tab_$idx"),
                        ) {
                            Box(modifier = Modifier.padding(horizontal = 18.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) IronDark else ParchmentWhite,
                                )
                            }
                        }
                    }
                }

                // Content list
                if (tab == 0) {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    ) {
                        items(shop.offers, key = { it.id }) { offer ->
                            val isEquip = offer.kind == ShopOfferKind.EQUIPMENT
                            val owned = isEquip && offer.id in hud.stats.ownedEquipmentIds
                            val canAfford = coins >= offer.price
                            Surface(
                                color = IronDark.copy(alpha = 0.88f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (owned) StealthEmerald.copy(alpha = 0.45f) else MistOutline.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = if (isEquip) Icons.Default.Shield else Icons.Default.LocalDrink,
                                        contentDescription = null,
                                        tint = if (isEquip) ShopTeal else StealthEmerald,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text(
                                                text = offer.name,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                color = ParchmentWhite,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (offer.statSummary.isNotEmpty()) {
                                                Text(
                                                    text = offer.statSummary,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = ShopTeal,
                                                )
                                            }
                                        }
                                        Text(
                                            text = offer.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = AshMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Button(
                                        onClick = { onBuy(offer.id) },
                                        enabled = !owned && canAfford,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = AmberGold,
                                            contentColor = IronDark,
                                            disabledContainerColor = MistOutline.copy(alpha = 0.28f),
                                            disabledContentColor = AshMuted,
                                        ),
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("shop_buy_${offer.id}"),
                                    ) {
                                        Text(
                                            text = if (owned) "Possui" else "${offer.price}g",
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    val sellableEquips = remember(hud.stats) {
                        val equipped = setOfNotNull(
                            hud.stats.equippedWeaponId,
                            hud.stats.equippedArmorId,
                            hud.stats.equippedNecklaceId,
                            hud.stats.equippedBraceletId,
                        )
                        hud.stats.ownedEquipmentIds
                            .filterNot { it in equipped }
                            .mapNotNull { RpgCatalog.equipById(it) }
                    }
                    val sellableDrops = remember(hud.stats) {
                        hud.stats.drops.entries
                            .filter { it.value > 0 && it.key != RpgCatalog.DROP_DOOR_KEY_ID && it.key != RpgCatalog.DROP_ICE_GLAND_ID }
                            .map { it.key to it.value }
                    }

                    if (sellableEquips.isEmpty() && sellableDrops.isEmpty()) {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text(
                                text = "Nenhum equipamento sobrando ou espólio para vender.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = AshMuted,
                            )
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                        ) {
                            items(sellableEquips, key = { "eq_${it.id}" }) { item ->
                                Surface(
                                    color = IronDark.copy(alpha = 0.88f),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, MistOutline.copy(alpha = 0.4f)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(item.name, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = ParchmentWhite)
                                            Text(item.slot.displayName, style = MaterialTheme.typography.labelSmall, color = AshMuted)
                                        }
                                        Button(
                                            onClick = { onSellEquip(item.id) },
                                            colors = ButtonDefaults.buttonColors(containerColor = StealthEmerald, contentColor = IronDark),
                                            modifier = Modifier.heightIn(min = 48.dp).testTag("shop_sell_eq_${item.id}"),
                                        ) {
                                            Text("+${item.sellPrice}g", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                            items(sellableDrops, key = { "dr_${it.first}" }) { (dropId, qty) ->
                                val meta = RpgCatalog.dropsMeta[dropId]
                                val sellPrice = RpgCatalog.dropSellPrice(dropId)
                                Surface(
                                    color = IronDark.copy(alpha = 0.88f),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, MistOutline.copy(alpha = 0.4f)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(meta?.name ?: dropId, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = ParchmentWhite)
                                            Text("Quantidade: x$qty", style = MaterialTheme.typography.labelSmall, color = AshMuted)
                                        }
                                        Button(
                                            onClick = { onSellDrop(dropId) },
                                            colors = ButtonDefaults.buttonColors(containerColor = StealthEmerald, contentColor = IronDark),
                                            modifier = Modifier.heightIn(min = 48.dp).testTag("shop_sell_drop_$dropId"),
                                        ) {
                                            Text("+${sellPrice}g", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Cozy Inn rest modal restoring 100% HP/SP/MP for the whole party.
 */
@Composable
fun InnOverlay(
    inn: InnState,
    coins: Int,
    onConfirmRest: () -> Unit,
    onClose: () -> Unit,
) {
    val canAfford = coins >= inn.costCoins
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid.copy(alpha = 0.72f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            color = BarkSurface.copy(alpha = 0.97f),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.5.dp, AmberGold.copy(alpha = 0.78f)),
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .testTag("inn_overlay"),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Default.Hotel, contentDescription = null, tint = ShopGold, modifier = Modifier.size(26.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = inn.innName,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = ParchmentWhite,
                        )
                        Text(
                            text = inn.keeperName,
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberGlow,
                        )
                    }
                    Text(
                        text = "$coins ouro",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = ShopGold,
                    )
                }

                Text(
                    text = inn.statusMessage.ifEmpty { inn.description },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (inn.statusMessage.isNotEmpty()) {
                        if (canAfford) StealthEmerald else BloodBright
                    } else AshMuted,
                )

                Spacer(Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onClose,
                        border = BorderStroke(1.dp, MistOutline),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("inn_close_button"),
                    ) {
                        Text("Sair", color = ParchmentWhite)
                    }
                    Button(
                        onClick = onConfirmRest,
                        enabled = canAfford,
                        colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = IronDark),
                        modifier = Modifier.weight(1.2f).heightIn(min = 48.dp).testTag("inn_confirm_button"),
                    ) {
                        Text(
                            text = "Descansar (${inn.costCoins}g)",
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.2.sp,
                        )
                    }
                }
            }
        }
    }
}
