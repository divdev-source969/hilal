package app.hilal

import android.content.Context
import java.time.LocalDate

data class City(val display: String, val api: String)

/** All 58 wilayas. [api] is the city name Aladhan understands. */
val CITIES: List<City> = listOf(
    City("Alger", "Algiers"),
    City("Adrar", "Adrar"),
    City("Chlef", "Chlef"),
    City("Laghouat", "Laghouat"),
    City("Oum El Bouaghi", "Oum El Bouaghi"),
    City("Batna", "Batna"),
    City("Béjaïa", "Bejaia"),
    City("Biskra", "Biskra"),
    City("Béchar", "Bechar"),
    City("Blida", "Blida"),
    City("Bouira", "Bouira"),
    City("Tamanrasset", "Tamanrasset"),
    City("Tébessa", "Tebessa"),
    City("Tlemcen", "Tlemcen"),
    City("Tiaret", "Tiaret"),
    City("Tizi Ouzou", "Tizi Ouzou"),
    City("Djelfa", "Djelfa"),
    City("Jijel", "Jijel"),
    City("Sétif", "Setif"),
    City("Saïda", "Saida"),
    City("Skikda", "Skikda"),
    City("Sidi Bel Abbès", "Sidi Bel Abbes"),
    City("Annaba", "Annaba"),
    City("Guelma", "Guelma"),
    City("Constantine", "Constantine"),
    City("Médéa", "Medea"),
    City("Mostaganem", "Mostaganem"),
    City("M'Sila", "M'Sila"),
    City("Mascara", "Mascara"),
    City("Ouargla", "Ouargla"),
    City("Oran", "Oran"),
    City("El Bayadh", "El Bayadh"),
    City("Illizi", "Illizi"),
    City("Bordj Bou Arréridj", "Bordj Bou Arreridj"),
    City("Boumerdès", "Boumerdes"),
    City("El Tarf", "El Tarf"),
    City("Tindouf", "Tindouf"),
    City("Tissemsilt", "Tissemsilt"),
    City("El Oued", "El Oued"),
    City("Khenchela", "Khenchela"),
    City("Souk Ahras", "Souk Ahras"),
    City("Tipaza", "Tipaza"),
    City("Mila", "Mila"),
    City("Aïn Defla", "Ain Defla"),
    City("Naâma", "Naama"),
    City("Aïn Témouchent", "Ain Temouchent"),
    City("Ghardaïa", "Ghardaia"),
    City("Relizane", "Relizane"),
    City("Timimoun", "Timimoun"),
    City("Bordj Badji Mokhtar", "Bordj Badji Mokhtar"),
    City("Ouled Djellal", "Ouled Djellal"),
    City("Béni Abbès", "Beni Abbes"),
    City("In Salah", "In Salah"),
    City("In Guezzam", "In Guezzam"),
    City("Touggourt", "Touggourt"),
    City("Djanet", "Djanet"),
    City("El M'Ghair", "El Meghaier"),
    City("El Menia", "El Menia"),
)

val PRAYERS = listOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha")

/** The translated label for a prayer key used in the data ("Fajr", "Sunrise", ...). */
fun prayerRes(key: String): Int = when (key) {
    "Sunrise" -> R.string.prayer_sunrise
    "Dhuhr" -> R.string.prayer_dhuhr
    "Asr" -> R.string.prayer_asr
    "Maghrib" -> R.string.prayer_maghrib
    "Isha" -> R.string.prayer_isha
    else -> R.string.prayer_fajr
}

/** One day of times in Algeria local time ("HH:mm" strings). */
data class DayTimes(val date: LocalDate, val times: Map<String, String>, val hijri: String)

fun savedCity(ctx: Context): City {
    val i = ctx.getSharedPreferences("hilal", Context.MODE_PRIVATE).getInt("city", 0)
    return CITIES[i.coerceIn(0, CITIES.lastIndex)]
}
