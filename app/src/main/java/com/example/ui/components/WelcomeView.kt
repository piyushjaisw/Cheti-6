package com.example.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.ChatPersona
import com.example.ui.theme.ChetiTheme
import com.example.ui.theme.PlayfairDisplayFontFamily
import kotlinx.coroutines.delay

private val WarmGold = Color(0xFFF5B014)
private val WarmSaffron = Color(0xFFFF7A18)
private val RoyalBlue = Color(0xFF1E3A8A)

private data class SuggestionItem(
    val title: String,
    val subtitle: String,
    val prompt: String,
    val icon: ImageVector,
    val tint: Color
)

private val DefaultSuggestions = listOf(
    SuggestionItem(
        title = "Aasan Bhasha Mein",
        subtitle = "Quantum computing ko example se samjhao",
        prompt = "Quantum computing ko bahut aasan Hindi (Hinglish) mein ek everyday example ke saath samjhao.",
        icon = Icons.Rounded.AutoAwesome,
        tint = WarmSaffron
    ),
    SuggestionItem(
        title = "Smart Email Likho",
        subtitle = "Manager se 2 din ki chhutti ke liye",
        prompt = "Mere manager ko 2 din ki leave ke liye ek polite, clear aur professional email likho.",
        icon = Icons.Rounded.Email,
        tint = Color(0xFF3B82F6)
    ),
    SuggestionItem(
        title = "Code Banwao",
        subtitle = "Python secure password generator",
        prompt = "Python mein ek secure random password generator banao jisme length aur symbols choose kar sakein, clean comments ke saath.",
        icon = Icons.Rounded.Code,
        tint = Color(0xFF10B981)
    ),
    SuggestionItem(
        title = "Business Ideas",
        subtitle = "₹10,000 se kam budget mein side income",
        prompt = "India mein ₹10,000 se kam budget mein shuru hone wale 5 practical online business ideas batao.",
        icon = Icons.Rounded.Lightbulb,
        tint = WarmGold
    )
)

private val KnownMaleNames = setOf(
    "piyush", "rahul", "rohit", "aman", "raj", "arjun", "vikram", "ankit", "amit", "sumit",
    "sachin", "mohit", "vishal", "deepak", "suraj", "vivek", "nikhil", "harsh", "karan", "dev",
    "yash", "aditya", "ayush", "siddharth", "abhishek", "gaurav", "manish", "akash", "rakesh",
    "ravi", "ajay", "vijay", "sandeep", "mukesh", "suresh", "ramesh", "sonu", "monu", "raju",
    "shiva", "shivam", "krishna", "ram", "shyam", "varun", "tarun", "aryan", "aarav", "rohan",
    "sohan", "mohan", "kunal", "prashant", "prateek", "saurabh", "shubham", "tushar", "uday",
    "umesh", "vinay", "vinod", "ashish", "atul", "bharat", "chetan", "dinesh", "gopal",
    "harish", "hemant", "himanshu", "ishaan", "jatin", "jay", "kartik", "lokesh", "mayank",
    "neeraj", "nitin", "om", "pankaj", "parth", "pawan", "prakash", "pranav", "prince",
    "rajesh", "rajat", "rishi", "sagar", "sahil", "sameer", "samir", "sanjay", "saurav",
    "shankar", "sunil", "swapnil", "tejas", "vikas", "vishnu", "yashwant", "arav", "reyansh",
    "vivaan", "kabir", "dhruv", "anurag", "arpit", "rishabh", "uttam", "narayan", "mahesh",
    "naresh", "kamlesh", "brijesh", "pradeep", "kuldeep", "sandeep", "jitendra", "devendra",
    "narendra", "surendra", "upendra", "yogesh", "ganesh", "ritesh", "hitesh", "nitesh",
    "subham", "abhinav", "adnan", "arman", "farhan", "imran", "salman", "shahrukh", "sameer",
    "aamir", "irfan", "zaid", "ali", "umar", "zain", "boy", "ladka", "bhai", "dost"
)

private val KnownFemaleNames = setOf(
    "saina", "shaina", "shayna", "sayna", "shayari", "shairi", "priya", "anjali", "neha",
    "pooja", "puja", "kavya", "shreya", "aarti", "arti", "divya", "sneha", "nisha", "ritika",
    "muskan", "khushi", "simran", "tanvi", "komal", "ritu", "sapna", "swati", "meera", "radha",
    "sita", "geeta", "gita", "rekha", "sunita", "anita", "payal", "nidhi", "jyoti", "archana",
    "bhavna", "chandni", "deepika", "ekta", "fatima", "hema", "isha", "juhi", "kajal", "lakshmi",
    "laxmi", "mahi", "nancy", "palak", "rani", "sakshi", "tina", "uma", "varsha", "zara",
    "ayesha", "alia", "shruti", "aditi", "kriti", "rhea", "riya", "diya", "ananya", "saanvi",
    "sanvi", "myra", "pari", "aanya", "avani", "bhumi", "chhavi", "damini", "eshita", "gauri",
    "harsha", "ishita", "janvi", "jhanvi", "kanika", "kavita", "kirti", "komal", "lavanya",
    "madhu", "mamta", "manisha", "megha", "monika", "namrata", "nandini", "neelam", "nikita",
    "noor", "pallavi", "pragya", "pratibha", "preeti", "priti", "priyanka", "rachna", "radhika",
    "rashmi", "reena", "renu", "richa", "roshni", "ruchi", "rupali", "sadhna", "saloni",
    "sangeeta", "saniya", "sania", "sarita", "seema", "shabnam", "shalini", "sheetal", "shikha",
    "shilpa", "shivani", "shweta", "smita", "sonal", "sonam", "sonia", "sonali", "sudha",
    "suhani", "sumita", "supriya", "surbhi", "sushma", "tanu", "tanya", "trisha", "tulsi",
    "urvashi", "vaishali", "vandana", "veena", "vidya", "vijaya", "yamini", "yasmin", "aishwarya",
    "akanksha", "alka", "amisha", "amrita", "anushka", "aparna", "aradhya", "ashwini", "babita",
    "charu", "chetna", "deepti", "garima", "gunjan", "himani", "jyotsna", "kalyani", "karishma",
    "mahima", "mala", "meenal", "mridula", "naina", "navya", "niharika", "nutan", "ojaswi",
    "pavitra", "poonam", "prerna", "rakhi", "reema", "rimjhim", "savita", "shagun", "sharda",
    "simi", "smriti", "sobia", "srishti", "sweta", "taruna", "usha", "varnika", "vibha", "zoya",
    "girl", "ladki", "didi", "behen"
)

/**
 * Picks whether to start the New Chat hero crossfade on the Namaste Boy (true)
 * or Namaste Girl (false) illustration based on the user's first name,
 * falling back to the active voice gender preference if the name is unknown.
 */
private fun detectInitialShowBoy(rawName: String, preferredMale: Boolean): Boolean {
    val firstToken = rawName
        .trim()
        .lowercase()
        .split(Regex("[\\s._-]+"))
        .firstOrNull { it.isNotBlank() }
        ?.filter { it.isLetter() }
        .orEmpty()

    if (firstToken.isEmpty()) return preferredMale
    if (firstToken in KnownFemaleNames) return false
    if (firstToken in KnownMaleNames) return true

    // Gentle heuristic only for unmistakable Indian feminine endings when not in curated list
    if (firstToken.length >= 4 && (
            firstToken.endsWith("ika") ||
            firstToken.endsWith("ita") ||
            firstToken.endsWith("ini") ||
            firstToken.endsWith("priya") ||
            firstToken.endsWith("wati") ||
            firstToken.endsWith("devi")
        )
    ) {
        return false
    }

    return preferredMale
}

/**
 * Clean, welcoming New Chat hero screen featuring the Namaste Boy & Girl illustrations
 * exclusively. They start with the portrait matching the user's name/voice preference
 * and continuously fade in/out smoothly between both. Once chatting starts, this view disappears.
 */
@Composable
fun WelcomeView(
    userName: String,
    selectedPersona: ChatPersona,
    onSelectPersona: (ChatPersona) -> Unit,
    onSuggestionClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    preferredMale: Boolean = true
) {
    val extended = ChetiTheme.extended
    val cleanName = userName.trim().ifBlank { "Dost" }

    val initialShowBoy = remember(cleanName, preferredMale) {
        detectInitialShowBoy(cleanName, preferredMale)
    }
    var showBoy by remember(cleanName, preferredMale) {
        mutableStateOf(initialShowBoy)
    }
    var manualFlipTick by remember { mutableIntStateOf(0) }

    // Continuously crossfade smoothly between Namaste Boy and Namaste Girl
    LaunchedEffect(cleanName, preferredMale, manualFlipTick) {
        while (true) {
            delay(3600L)
            showBoy = !showBoy
        }
    }

    val floatTransition = rememberInfiniteTransition(label = "namaste_hero_float")
    val floatY by floatTransition.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "float_y"
    )

    val portraitShape = RoundedCornerShape(
        topStart = 96.dp,
        topEnd = 96.dp,
        bottomStart = 28.dp,
        bottomEnd = 28.dp
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        // Soft warm golden-saffron ambient halo matched to the Namaste saree palette
        Box(
            modifier = Modifier
                .size(310.dp)
                .offset(y = (-88).dp)
                .background(
                    Brush.radialGradient(
                        listOf(
                            WarmGold.copy(alpha = if (extended.isDark) 0.22f else 0.28f),
                            WarmSaffron.copy(alpha = if (extended.isDark) 0.10f else 0.12f),
                            Color.Transparent
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Large exclusive Namaste hero portrait (alternates smoothly between Boy & Girl)
            Box(
                modifier = Modifier
                    .offset(y = floatY.dp)
                    .size(width = 168.dp, height = 214.dp)
                    .shadow(
                        elevation = if (extended.isDark) 20.dp else 14.dp,
                        shape = portraitShape,
                        ambientColor = WarmGold.copy(alpha = 0.45f),
                        spotColor = WarmSaffron.copy(alpha = 0.50f)
                    )
                    .clip(portraitShape)
                    .border(
                        width = 2.5.dp,
                        brush = Brush.linearGradient(
                            listOf(WarmGold, WarmSaffron, RoyalBlue.copy(alpha = 0.85f))
                        ),
                        shape = portraitShape
                    )
                    .background(Color.White)
                    .clickable {
                        showBoy = !showBoy
                        manualFlipTick++
                    }
                    .testTag("welcome_namaste_hero")
                    .padding(top = 6.dp, start = 4.dp, end = 4.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                Crossfade(
                    targetState = showBoy,
                    animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
                    label = "namaste_gender_crossfade",
                    modifier = Modifier.fillMaxSize()
                ) { isBoy ->
                    Image(
                        painter = painterResource(
                            id = if (isBoy) R.drawable.cheti_namaste_boy else R.drawable.cheti_namaste
                        ),
                        contentDescription = if (isBoy) {
                            "CHETI AI Namaste Boy Welcome"
                        } else {
                            "CHETI AI Namaste Girl Welcome"
                        },
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Subtle dual portrait indicator dots (Boy / Girl fade sync)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val activeFirst = initialShowBoy == showBoy
                Box(
                    modifier = Modifier
                        .size(width = if (activeFirst) 18.dp else 6.dp, height = 6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (activeFirst) WarmSaffron else WarmGold.copy(alpha = 0.35f))
                )
                Box(
                    modifier = Modifier
                        .size(width = if (!activeFirst) 18.dp else 6.dp, height = 6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (!activeFirst) WarmSaffron else WarmGold.copy(alpha = 0.35f))
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Subtle refined brand pill
            Surface(
                shape = RoundedCornerShape(50),
                color = if (extended.isDark) WarmGold.copy(alpha = 0.14f) else WarmGold.copy(alpha = 0.18f),
                border = BorderStroke(1.dp, WarmGold.copy(alpha = 0.45f))
            ) {
                Text(
                    text = "CHETI AI  •  Aapka Apna Dost",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = if (extended.isDark) WarmGold else Color(0xFF9A5B00),
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.6.sp
                    ),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Refined Display Greeting
            Text(
                text = "Namaste, $cleanName!",
                style = MaterialTheme.typography.displaySmall.copy(
                    fontFamily = PlayfairDisplayFontFamily,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold,
                    fontSize = 31.sp,
                    lineHeight = 38.sp
                ),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Aaj kis cheez mein madad karoon?\nBolo, poochho ya kuch naya shuru karo.",
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 21.sp,
                    fontWeight = FontWeight.Medium
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 320.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Smart Mode Chips
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ChatPersona.entries.forEach { persona ->
                    val isSelected = selectedPersona == persona
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectPersona(persona) },
                        label = {
                            Text(
                                text = persona.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = extended.subtleBorder,
                            selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                        ),
                        modifier = Modifier.testTag("persona_chip_${persona.key}")
                    )
                }
            }

            if (selectedPersona != ChatPersona.GENERAL) {
                Text(
                    text = "${selectedPersona.label} mode — ${selectedPersona.shortHint}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    ),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Polished 2x2 Suggestion Grid
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DefaultSuggestions.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { item ->
                            SuggestionCard(
                                item = item,
                                onClick = { onSuggestionClick(item.prompt) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun SuggestionCard(
    item: SuggestionItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = ChetiTheme.extended
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("suggestion_card"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, extended.subtleBorder),
        tonalElevation = if (extended.isDark) 1.dp else 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(item.tint.copy(alpha = if (extended.isDark) 0.18f else 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = null,
                    tint = item.tint,
                    modifier = Modifier.size(19.dp)
                )
            }
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = item.subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 17.sp
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
