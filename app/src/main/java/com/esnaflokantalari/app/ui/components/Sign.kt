package com.esnaflokantalari.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.esnaflokantalari.app.R
import com.esnaflokantalari.app.data.TURKISH
import com.esnaflokantalari.app.model.FoodCategory
import com.esnaflokantalari.app.ui.theme.SignColor
import com.esnaflokantalari.app.ui.theme.SignLettering
import kotlin.math.roundToInt

// Uygulamanın görsel dili: emaye dükkân tabelası. Yemek türleri ve lokantalar kendi
// renginde, yer adları mavi, şehirler plakasıyla görünür.

/** Emaye tabela zemini: düz renk ve kenarın [rim] kadar içinde ince bir çizgi. */
fun Modifier.sign(color: SignColor, corner: Dp, rim: Dp, line: Dp): Modifier = this
    .clip(RoundedCornerShape(corner))
    .background(color.background)
    .drawBehind {
        val inset = (rim + line / 2).toPx()
        drawRoundRect(
            color = color.content,
            topLeft = Offset(inset, inset),
            size = Size(size.width - 2 * inset, size.height - 2 * inset),
            cornerRadius = CornerRadius((corner.toPx() - inset).coerceAtLeast(0f)),
            style = Stroke(line.toPx()),
        )
    }

val FoodCategory.signColor: SignColor
    get() = when (this) {
        FoodCategory.Kebap, FoodCategory.Doner, FoodCategory.Kofte -> SignColor.Red
        FoodCategory.Lokanta, FoodCategory.Corba -> SignColor.Green
        FoodCategory.Pide, FoodCategory.Kahvalti, FoodCategory.Manti -> SignColor.Yellow
        FoodCategory.Balik -> SignColor.Blue
    }

@get:DrawableRes
private val FoodCategory.glyph: Int
    get() = when (this) {
        FoodCategory.Lokanta -> R.drawable.ic_food_lokanta
        FoodCategory.Kebap -> R.drawable.ic_food_kebap
        FoodCategory.Pide -> R.drawable.ic_food_pide
        FoodCategory.Doner -> R.drawable.ic_food_doner
        FoodCategory.Corba -> R.drawable.ic_food_corba
        FoodCategory.Balik -> R.drawable.ic_food_balik
        FoodCategory.Kahvalti -> R.drawable.ic_food_kahvalti
        FoodCategory.Kofte -> R.drawable.ic_food_kofte
        FoodCategory.Manti -> R.drawable.ic_food_manti
    }

/** Yemek türünün çizimi. Adı hep yanında yazdığı için ayrıca okunmaz. */
@Composable
fun FoodGlyph(category: FoodCategory, tint: Color, size: Dp, modifier: Modifier = Modifier) {
    Icon(painterResource(category.glyph), contentDescription = null, tint = tint, modifier = modifier.size(size))
}

/** Listedeki lokantanın başındaki küçük tabela. */
@Composable
fun FoodTile(category: FoodCategory, modifier: Modifier = Modifier, size: Dp = 54.dp) {
    val color = category.signColor
    Box(
        modifier = modifier.size(size).sign(color, corner = size / 4, rim = size / 18, line = 1.25.dp),
        contentAlignment = Alignment.Center,
    ) {
        FoodGlyph(category, color.content, size * 0.62f)
    }
}

/** Uygulamanın işareti. Adı hep yanında yazdığı için ayrıca okunmaz. */
@Composable
fun BrandMark(size: Dp, color: Color) {
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        // Uygulama simgesi için çizildiğinden dört yanında çeyrek boşluk var; iki kat çizilince o boşluk dışarıda kalır.
        Icon(
            painterResource(R.drawable.ic_brand_mark),
            contentDescription = null,
            tint = color,
            modifier = Modifier.requiredSize(size * 2),
        )
    }
}

/** Uygulama simgesinin aynısı. */
@Composable
fun BrandTile(size: Dp) {
    Box(
        modifier = Modifier.size(size).clip(RoundedCornerShape(size / 4)).background(SignColor.Red.background),
        contentAlignment = Alignment.Center,
    ) {
        BrandMark(size * 0.75f, SignColor.Red.content)
    }
}

/** Büyük harfli tabela yazısı. Ekran okuyucu [text]'i başlık olarak, yazıldığı gibi okur. */
@Composable
fun SignTitle(text: String, color: Color, maxSize: Int, maxLines: Int, modifier: Modifier = Modifier) {
    SignText(
        remember(text) { text.uppercase(TURKISH) },
        color,
        maxSize,
        maxLines,
        modifier.clearAndSetSemantics {
            this.text = AnnotatedString(text)
            heading()
        },
    )
}

/** Tabela yazısı: kelimeleri bölmeden [maxLines] satıra sığan en büyük boyda, en çok [maxSize] sp. */
@Composable
fun SignText(
    text: String,
    color: Color,
    maxSize: Int,
    maxLines: Int,
    modifier: Modifier = Modifier,
    textAlign: TextAlign = TextAlign.Start,
) {
    BoxWithConstraints(modifier) {
        val size = signTextSize(remember(text) { listOf(text) }, maxWidth, maxSize, maxLines)
        Text(text, style = signStyle(size), color = color, textAlign = textAlign)
    }
}

/** [texts] içindekilerin hepsinin [width] genişliğe, kelime bölünmeden [maxLines] satırda sığdığı en büyük boy (sp). */
@Composable
fun signTextSize(texts: List<String>, width: Dp, maxSize: Int, maxLines: Int): Int {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    return remember(measurer, density, texts, width, maxSize, maxLines) {
        val pixels = with(density) { width.roundToPx() }
        // Büyük yazı ayarında alt sınır da küçülür; ekranda yine en az bu boyda görünür.
        val minSize = (MIN_SIGN_SIZE / density.fontScale).roundToInt()
        (maxSize downTo minSize step if (maxSize > 20) 2 else 1)
            .firstOrNull { size -> texts.all { measurer.fits(it, signStyle(size), pixels, maxLines) } }
            ?: minSize
    }
}

/** [size] sp boyunda [lines] satırlık tabela yazısının yüksekliği. */
@Composable
fun signTextHeight(size: Int, lines: Int): Dp {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    return remember(measurer, density, size, lines) {
        with(density) { measurer.measure(List(lines) { "Ağ" }.joinToString("\n"), signStyle(size)).size.height.toDp() }
    }
}

private fun signStyle(size: Int) = SignLettering.copy(fontSize = size.sp, lineHeight = (size * 1.04f).sp)

private const val MIN_SIGN_SIZE = 12

/** Satır yalnızca boşluktan, tireden ya da eğik çizgiden sonra bölünebilir. */
private val BREAKS = Regex("\\s+|(?<=[-/])")

private fun TextMeasurer.fits(text: String, style: TextStyle, width: Int, maxLines: Int): Boolean =
    text.split(BREAKS).all { measure(it, style, softWrap = false).size.width <= width } &&
        measure(text, style, constraints = Constraints(maxWidth = width)).lineCount <= maxLines

/** İl plakası: solda mavi şerit, yanında il kodu. Şehrin adı yanında yazar; ekran okuyucu atlar. */
@Composable
fun PlateBadge(plate: Int, modifier: Modifier = Modifier, height: Dp = 34.dp) {
    val shape = RoundedCornerShape(height / 6)
    val density = LocalDensity.current
    // Plaka yazı ayarıyla büyümez; yanındaki ad büyür.
    fun size(share: Float) = with(density) { (height * share).toSp() }

    Row(
        modifier = modifier
            .size(width = height * 1.9f, height = height)
            .clip(shape)
            .background(Color.White)
            .border(1.5.dp, PLATE_INK, shape)
            .clearAndSetSemantics {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.fillMaxHeight().width(height * 0.44f).background(PLATE_BLUE),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Text(
                "TR",
                style = SignLettering,
                fontSize = size(0.29f),
                lineHeight = size(0.4f),
                color = Color.White,
                modifier = Modifier.padding(bottom = 1.dp),
            )
        }
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
            Text(
                plate.toString().padStart(2, '0'),
                style = SignLettering,
                fontSize = size(0.76f),
                lineHeight = size(0.8f),
                color = PLATE_INK,
                maxLines = 1,
            )
        }
    }
}

private val PLATE_INK = Color(0xFF14202B)
private val PLATE_BLUE = Color(0xFF1D4F9C)
