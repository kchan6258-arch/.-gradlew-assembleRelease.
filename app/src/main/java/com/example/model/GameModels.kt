package com.example.model

enum class Role {
    SURVIVOR,
    KILLER
}

enum class KillerType(
    val displayName: String,
    val title: String,
    val moveSpeed: Float,
    val terrorRadius: Float,
    val powerName: String,
    val powerSummary: String
) {
    TRAPPER(
        displayName = "The Trapper",
        title = "Evan MacMillan",
        moveSpeed = 115f,
        terrorRadius = 340f,
        powerName = "Bear Trap",
        powerSummary = "Place lethal steel traps in grass, loops, and windows to immobilize & injure fleeing Survivors."
    ),
    WRAITH(
        displayName = "The Wraith",
        title = "Philip Ojomo",
        moveSpeed = 115f,
        terrorRadius = 340f,
        powerName = "Wailing Bell",
        powerSummary = "Cloak into the spirit world for +28% speed and zero Terror Radius, then uncloak with a deadly ambush lunge."
    ),
    HUNTRESS(
        displayName = "The Huntress",
        title = "Anna",
        moveSpeed = 110f,
        terrorRadius = 260f,
        powerName = "Hunting Hatchets",
        powerSummary = "Hurl razor-sharp hatchets across pallets and windows (5 carried; reload at Lockers)."
    ),
    ZOAN(
        displayName = "The Zoan",
        title = "Zoan",
        moveSpeed = 118f,
        terrorRadius = 360f,
        powerName = "Feral Beast Shift",
        powerSummary = "Channel primal beast instincts to surge forward with ferocious instincts and heightened tracking."
    )
}

enum class SurvivorCharacter(
    val displayName: String,
    val subtitle: String,
    val jacketHex: Long,
    val hairHex: Long,
    val isImmortal: Boolean = false
) {
    DWIGHT("Dwight", "Nervous Leader", 0xFFD9E0E8, 0xFF3E2B22),
    MEG("Meg", "Track Sprinter", 0xFFC73848, 0xFFA64B2A),
    CLAUDETTE("Claudette", "Field Botanist", 0xFF7D538C, 0xFF211A1E),
    JAKE("Jake", "Forest Saboteur", 0xFF4A6B4E, 0xFF1D1B22),
    AKEYIRA("Akeyira", "16yo Immortal Girl", 0xFFE91E63, 0xFF1A1A1A, isImmortal = true)
}

enum class TrialMap(
    val displayName: String,
    val realmName: String,
    val description: String
) {
    MACMILLAN("Cursed Pine Woods", "Hutan Kabut Kelam", "Dense midnight pines, drifting ground mist, mossy tombstones, and the abandoned wooden shack."),
    AUTOHAVEN("Deadwood Mire", "Rawa Pohon Mati", "Twisted dead trees, eerie toxic swamp fog, sunken graves, and tight forest loops."),
    ASYLUM("Haunted Shrine", "Kuil Hutan Terkutuk", "Overgrown stone shrines deep inside the cursed woods, iron gates, and blood-stained clearings.")
}

enum class SurvivorPerk(
    val title: String,
    val costBp: Int,
    val summary: String,
    val accentHex: Long
) {
    SPRINT_BURST("Sprint Burst", 0, "Sprinting grants +50% speed for 3s (35s Exhaustion).", 0xFFE89B2D),
    SELF_CARE("Self-Care", 0, "Heal yourself without a Med-Kit at 65% speed.", 0xFF4AD9C8),
    SPINE_CHILL("Spine Chill", 4000, "Alerts when Killer looks toward you & boosts repair/heal speed by 12%.", 0xFFA970FF),
    BORROWED_TIME("Borrowed Time", 5000, "Unhooked allies gain 10s Endurance protection & +10% haste.", 0xFF43C978),
    KINDRED("Kindred", 4500, "While anyone is hooked, reveal all Survivor auras and nearby Killer aura.", 0xFF56B4E9),
    ADRENALINE("Adrenaline", 6000, "Instantly heal 1 health state & burst +45% speed when 5th Gen finishes.", 0xFFD91E36)
}

enum class KillerPerk(
    val title: String,
    val costBp: Int,
    val summary: String,
    val accentHex: Long
) {
    BRUTAL_STRENGTH("Brutal Strength", 0, "Break dropped pallets and damage generators 30% faster.", 0xFFE89B2D),
    DISCORDANCE("Discordance", 0, "Generators worked on by 2+ Survivors highlight bright yellow.", 0xFFE8C547),
    BARBECUE("BBQ & Chilli", 5000, "Hooking a Survivor reveals distant Survivors' auras for 4s & +25% BP.", 0xFFD91E36),
    POP_GOES("Pop Goes the Weasel", 5500, "After hooking, your next Gen kick instantly removes 20% progress.", 0xFFA970FF),
    BAMBOOZLE("Bamboozle", 4500, "Vault windows 20% faster and block that window for Survivors for 12s.", 0xFF4AD9C8),
    HEX_NOED("Hex: NOED", 6500, "Once 5 Gens finish, gain +8% speed and Basic Attacks down in 1 hit.", 0xFFFF3B54)
}

enum class SurvivorItem(val displayName: String, val maxCharges: Float) {
    NONE("Empty Hands", 0f),
    MEDKIT("First-Aid Kit", 100f),
    FLASHLIGHT("Flashlight", 100f),
    TOOLBOX("Engineer's Toolbox", 100f)
}

enum class HealthState {
    HEALTHY,
    INJURED,
    DYING,
    CARRIED,
    HOOKED,
    ESCAPED,
    SACRIFICED
}

enum class SkillCheckKind {
    GENERATOR,
    HEAL,
    STRUGGLE
}

data class SkillCheckState(
    val active: Boolean = false,
    val kind: SkillCheckKind = SkillCheckKind.GENERATOR,
    val needleAngleDeg: Float = 0f,
    val targetStartDeg: Float = 150f,
    val targetWidthDeg: Float = 48f,
    val greatWidthDeg: Float = 14f
)

data class SurvivorEntity(
    val id: Int,
    val character: SurvivorCharacter,
    val isPlayer: Boolean,
    var x: Float,
    var y: Float,
    var facingAngle: Float = 0f,
    var health: HealthState = HealthState.HEALTHY,
    var healProgress: Float = 0f,
    var recoverProgress: Float = 0f,
    var bleedoutTimer: Float = 120f,
    var hookStage: Int = 0,
    var hookProgress: Float = 100f,
    var wiggleProgress: Float = 0f,
    var isCrouching: Boolean = false,
    var isSprinting: Boolean = false,
    var speedBoostTimer: Float = 0f,
    var exhaustionTimer: Float = 0f,
    var enduranceTimer: Float = 0f,
    var trappedTimer: Float = 0f,
    var inLockerId: Int? = null,
    var item: SurvivorItem = SurvivorItem.NONE,
    var itemCharges: Float = 0f,
    var flashlightActive: Boolean = false,
    var animTime: Float = 0f,
    var aiTargetX: Float = 0f,
    var aiTargetY: Float = 0f,
    var aiRetargetTimer: Float = 0f,
    var aiActionCooldown: Float = 0f
)

data class KillerEntity(
    val type: KillerType,
    val isPlayer: Boolean,
    var x: Float,
    var y: Float,
    var facingAngle: Float = 0f,
    var carryingSurvivorId: Int? = null,
    var attackCooldown: Float = 0f,
    var lungeTimer: Float = 0f,
    var stunTimer: Float = 0f,
    var blindTimer: Float = 0f,
    var isCloaked: Boolean = false,
    var cloakChannelProgress: Float = 0f,
    var isChannelingPower: Boolean = false,
    var trapsCarried: Int = 2,
    var hatchetsCarried: Int = 5,
    var popTimer: Float = 0f,
    var auraRevealTimer: Float = 0f,
    var animTime: Float = 0f,
    var aiPatrolIndex: Int = 0,
    var aiChaseTargetId: Int? = null,
    var aiDecisionTimer: Float = 0f
)

data class GeneratorObj(
    val id: Int,
    var x: Float,
    var y: Float,
    var progress: Float = 0f,
    var isCompleted: Boolean = false,
    var isRegressing: Boolean = false,
    var activeWorkers: Int = 0,
    var sparkTimer: Float = 0f
)

enum class PalletState { UPRIGHT, DROPPED, BROKEN }

data class PalletObj(
    val id: Int,
    val x: Float,
    val y: Float,
    val isVertical: Boolean,
    var state: PalletState = PalletState.UPRIGHT
)

data class WindowObj(
    val id: Int,
    val x: Float,
    val y: Float,
    val isVertical: Boolean,
    var blockedTimer: Float = 0f
)

data class HookObj(
    val id: Int,
    val x: Float,
    val y: Float,
    var hookedSurvivorId: Int? = null,
    var isSabotaged: Boolean = false
)

data class LockerObj(
    val id: Int,
    val x: Float,
    val y: Float,
    var occupantId: Int? = null
)

data class ChestObj(
    val id: Int,
    val x: Float,
    val y: Float,
    var searchProgress: Float = 0f,
    var isLooted: Boolean = false,
    val containedItem: SurvivorItem
)

data class ExitGateObj(
    val id: Int,
    val x: Float,
    val y: Float,
    val isLeftWall: Boolean,
    var switchProgress: Float = 0f,
    var isOpen: Boolean = false
)

data class HatchObj(
    val x: Float,
    val y: Float,
    var isVisible: Boolean = false,
    var isOpen: Boolean = false,
    var isClosedByKiller: Boolean = false
)

data class BearTrapObj(
    val id: Int,
    var x: Float,
    var y: Float,
    var isArmed: Boolean = true,
    var trappedSurvivorId: Int? = null
)

data class HatchetProjectile(
    val id: Int,
    var x: Float,
    var y: Float,
    val vx: Float,
    val vy: Float,
    var life: Float = 1.6f
)

data class ScratchMark(
    val x: Float,
    val y: Float,
    var life: Float = 7.0f
)

data class BloodPool(
    val x: Float,
    val y: Float,
    var life: Float = 14.0f
)

data class LoudNoisePing(
    val x: Float,
    val y: Float,
    val label: String,
    var life: Float = 3.2f
)

data class CrowFlock(
    val x: Float,
    val y: Float,
    var startledTimer: Float = 0f
)

data class ParticleFx(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var life: Float,
    val maxLife: Float,
    val colorHex: Long,
    val size: Float
)

enum class ContextPromptType {
    NONE,
    REPAIR_GEN,
    HEAL_ALLY,
    UNHOOK_ALLY,
    OPEN_GATE,
    SEARCH_CHEST,
    ESCAPE_HATCH,
    RECOVER_SELF,
    WIGGLE_FREE,
    DISARM_TRAP,
    SELF_CARE,
    DROP_PALLET,
    VAULT_WINDOW,
    ENTER_LOCKER,
    EXIT_LOCKER,
    PICKUP_SURVIVOR,
    HOOK_SURVIVOR,
    KICK_GEN,
    BREAK_PALLET,
    SEARCH_LOCKER,
    RELOAD_HATCHETS,
    CLOSE_HATCH,
    PICKUP_TRAP
}

data class TrialInput(
    val moveX: Float = 0f,
    val moveY: Float = 0f,
    val isSprinting: Boolean = false,
    val interactHeld: Boolean = false,
    val secondaryActionClicked: Boolean = false,
    val powerHeld: Boolean = false,
    val crouchToggleClicked: Boolean = false,
    val lockerClicked: Boolean = false,
    val itemHeld: Boolean = false,
    val attackClicked: Boolean = false,
    val skillCheckClicked: Boolean = false
)

data class TrialHudState(
    val playerRole: Role = Role.SURVIVOR,
    val gensRemaining: Int = 5,
    val exitGatesPowered: Boolean = false,
    val endgameCollapseActive: Boolean = false,
    val endgameCollapseSeconds: Float = 120f,
    val hatchOpen: Boolean = false,
    val terrorIntensity: Float = 0f,
