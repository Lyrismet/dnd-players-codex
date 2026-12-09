package com.lyrismet.incadent.feature.codex.domain.grouping

import com.lyrismet.incadent.core.format.foldForSearch
import com.lyrismet.incadent.core.format.joinWithDot
import com.lyrismet.incadent.core.preferences.AppLanguage

/** a character class of the SRD 5.1 with the subclasses it offers */
data class SrdClass(
    val names: SrdName,
    // the SRD 5.1 describes one per class, more can be listed here and the class sheet offers all of them
    val subclasses: List<SrdName>,
) {
    fun subclassNames(language: AppLanguage): List<String> = subclasses.map { it.of(language) }

    fun name(language: AppLanguage): String = names.of(language)

    /** true when [name] is this class in any language */
    fun isNamed(name: String): Boolean {
        val typed = name.trim().foldForSearch()
        return typed.isNotEmpty() && names.all.any { typed == it.foldForSearch() }
    }
}

/** the twelve classes the class sheet offers, in no particular order */
object SrdClasses {
    val all: List<SrdClass> =
        listOf(
            SrdClass(
                SrdName("Бард", "Bard", "Bardo", "Bardo", "Barde", "Bard"),
                listOf(
                    SrdName(
                        "Коллегия знаний",
                        "College of Lore",
                        "Colegio del Conocimiento",
                        "Colégio do Conhecimento",
                        "Schule des Wissens",
                        "Kolegium Wiedzy",
                    ),
                ),
            ),
            SrdClass(
                SrdName("Варвар", "Barbarian", "Bárbaro", "Bárbaro", "Barbar", "Barbarzyńca"),
                listOf(
                    SrdName(
                        "Путь берсерка",
                        "Path of the Berserker",
                        "Senda del Berserker",
                        "Caminho do Furioso",
                        "Pfad des Berserkers",
                        "Ścieżka Berserkera",
                    ),
                ),
            ),
            SrdClass(
                SrdName("Воин", "Fighter", "Guerrero", "Guerreiro", "Kämpfer", "Wojownik"),
                listOf(SrdName("Чемпион", "Champion", "Campeón", "Campeão", "Champion", "Czempion")),
            ),
            SrdClass(
                SrdName("Волшебник", "Wizard", "Mago", "Mago", "Magier", "Czarodziej"),
                listOf(
                    SrdName(
                        "Школа Воплощения",
                        "School of Evocation",
                        "Escuela de Evocación",
                        "Escola de Evocação",
                        "Schule der Hervorrufung",
                        "Szkoła Wywoływania",
                    ),
                ),
            ),
            SrdClass(
                SrdName("Друид", "Druid", "Druida", "Druida", "Druide", "Druid"),
                listOf(
                    SrdName(
                        "Круг земли",
                        "Circle of the Land",
                        "Círculo de la Tierra",
                        "Círculo da Terra",
                        "Zirkel des Landes",
                        "Krąg Ziemi",
                    ),
                ),
            ),
            SrdClass(
                SrdName("Жрец", "Cleric", "Clérigo", "Clérigo", "Kleriker", "Kapłan"),
                listOf(
                    SrdName(
                        "Домен жизни",
                        "Life Domain",
                        "Dominio de la Vida",
                        "Domínio da Vida",
                        "Domäne des Lebens",
                        "Domena Życia",
                    ),
                ),
            ),
            SrdClass(
                SrdName("Колдун", "Warlock", "Brujo", "Bruxo", "Hexenmeister", "Czarownik"),
                listOf(SrdName("Исчадие", "The Fiend", "El Infernal", "O Corruptor", "Der Unhold", "Diabeł")),
            ),
            SrdClass(
                SrdName("Монах", "Monk", "Monje", "Monge", "Mönch", "Mnich"),
                listOf(
                    SrdName(
                        "Путь открытой ладони",
                        "Way of the Open Hand",
                        "Camino de la Mano Abierta",
                        "Caminho da Mão Aberta",
                        "Weg der offenen Hand",
                        "Droga Otwartej Dłoni",
                    ),
                ),
            ),
            SrdClass(
                SrdName("Паладин", "Paladin", "Paladín", "Paladino", "Paladin", "Paladyn"),
                listOf(
                    SrdName(
                        "Клятва преданности",
                        "Oath of Devotion",
                        "Juramento de Entrega",
                        "Juramento de Devoção",
                        "Schwur der Hingabe",
                        "Przysięga Oddania",
                    ),
                ),
            ),
            SrdClass(
                SrdName("Плут", "Rogue", "Pícaro", "Ladino", "Schurke", "Łotrzyk"),
                listOf(SrdName("Вор", "Thief", "Ladrón", "Ladrão", "Dieb", "Złodziej")),
            ),
            SrdClass(
                SrdName("Следопыт", "Ranger", "Explorador", "Patrulheiro", "Waldläufer", "Łowca"),
                listOf(SrdName("Охотник", "Hunter", "Cazador", "Caçador", "Jäger", "Myśliwy")),
            ),
            SrdClass(
                SrdName("Чародей", "Sorcerer", "Hechicero", "Feiticeiro", "Zauberer", "Zaklinacz"),
                listOf(
                    SrdName(
                        "Наследие драконьей крови",
                        "Draconic Bloodline",
                        "Linaje Dracónico",
                        "Linhagem Dracônica",
                        "Drachenblutlinie",
                        "Smocza Krew",
                    ),
                ),
            ),
        )
}

/** the SRD classes whose name holds what is typed in any language, all of them while nothing is typed */
fun srdClassesMatching(
    query: String,
    language: AppLanguage,
): List<SrdClass> {
    val typed = query.trim().foldForSearch()
    return SrdClasses.all
        .filter { srd -> typed.isEmpty() || srd.names.all.any { typed in it.foldForSearch() } }
        .sortedBy { it.name(language) }
}

/** the SRD class [name] stands for, in any language */
fun srdClassNamed(name: String): SrdClass? = SrdClasses.all.firstOrNull { it.isNamed(name) }

/** true when [name] is a class of the SRD, in any language */
fun isSrdClass(name: String): Boolean = SrdClasses.all.any { it.isNamed(name) }

/** "Паладин · Клятва преданности", only the filled parts */
fun classLine(
    characterClass: String,
    subclass: String,
): String = joinWithDot(characterClass, subclass)
