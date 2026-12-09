package com.lyrismet.incadent.feature.codex.domain.grouping

import com.lyrismet.incadent.core.format.foldForSearch
import com.lyrismet.incadent.core.preferences.AppLanguage
import com.lyrismet.incadent.feature.codex.domain.model.CreatureType

/** a creature name from the SRD 5.1, only the name and the type, no stats */
data class SrdSpecies(
    val names: SrdName,
    val type: CreatureType,
) {
    fun name(language: AppLanguage): String = names.of(language)
}

const val SRD_SUGGESTION_LIMIT = 4

/** the SRD names that match what is typed, names that start with it first, an exact match is not offered again */
fun srdSuggestions(
    query: String,
    language: AppLanguage,
    limit: Int = SRD_SUGGESTION_LIMIT,
): List<SrdSpecies> {
    val typed = query.trim().foldForSearch()
    if (typed.isEmpty()) return emptyList()
    val matching =
        SrdCatalog.species
            .map { it to it.name(language).foldForSearch() }
            .filter { (_, name) -> typed in name && name != typed }
    return matching
        .sortedBy { (_, name) -> if (name.startsWith(typed)) 0 else 1 }
        .map { it.first }
        .take(limit)
}

/** the SRD names not yet among [existingNames] in any language, each with a negative select id no stored id meets */
fun srdNotAdded(existingNames: List<String>): List<Pair<Long, SrdSpecies>> {
    val have = existingNames.map { it.foldForSearch() }.toSet()
    return SrdCatalog.species
        .withIndex()
        .filter { (_, srd) -> srd.names.all.none { it.foldForSearch() in have } }
        .map { (index, srd) -> -(index + 1L) to srd }
}

/** the built-in list the species form suggests from */
object SrdCatalog {
    val species: List<SrdSpecies> =
        listOf(
            SrdSpecies(
                SrdName("Аболет", "Aboleth", "Aboleth", "Aboleth", "Aboleth", "Aboleth"),
                CreatureType.ABERRATION,
            ),
            SrdSpecies(
                SrdName("Летучая мышь", "Bat", "Murciélago", "Morcego", "Fledermaus", "Nietoperz"),
                CreatureType.BEAST,
            ),
            SrdSpecies(
                SrdName("Чёрный медведь", "Black Bear", "Oso negro", "Urso-negro", "Schwarzbär", "Czarny niedźwiedź"),
                CreatureType.BEAST,
            ),
            SrdSpecies(
                SrdName("Бурый медведь", "Brown Bear", "Oso pardo", "Urso-pardo", "Braunbär", "Niedźwiedź brunatny"),
                CreatureType.BEAST,
            ),
            SrdSpecies(
                SrdName("Волк", "Wolf", "Lobo", "Lobo", "Wolf", "Wilk"),
                CreatureType.BEAST,
            ),
            SrdSpecies(
                SrdName("Лютый волк", "Dire Wolf", "Lobo terrible", "Lobo atroz", "Schreckenswolf", "Straszliwy wilk"),
                CreatureType.BEAST,
            ),
            SrdSpecies(
                SrdName(
                    "Гигантский паук",
                    "Giant Spider",
                    "Araña gigante",
                    "Aranha gigante",
                    "Riesenspinne",
                    "Olbrzymi pająk",
                ),
                CreatureType.BEAST,
            ),
            SrdSpecies(
                SrdName(
                    "Гигантская крыса",
                    "Giant Rat",
                    "Rata gigante",
                    "Rato gigante",
                    "Riesenratte",
                    "Olbrzymi szczur",
                ),
                CreatureType.BEAST,
            ),
            SrdSpecies(
                SrdName(
                    "Гигантская лягушка",
                    "Giant Frog",
                    "Rana gigante",
                    "Sapo gigante",
                    "Riesenfrosch",
                    "Olbrzymia żaba",
                ),
                CreatureType.BEAST,
            ),
            SrdSpecies(
                SrdName("Кабан", "Boar", "Jabalí", "Javali", "Wildschwein", "Dzik"),
                CreatureType.BEAST,
            ),
            SrdSpecies(
                SrdName("Пантера", "Panther", "Pantera", "Pantera", "Panther", "Pantera"),
                CreatureType.BEAST,
            ),
            SrdSpecies(
                SrdName("Лев", "Lion", "León", "Leão", "Löwe", "Lew"),
                CreatureType.BEAST,
            ),
            SrdSpecies(
                SrdName("Крокодил", "Crocodile", "Cocodrilo", "Crocodilo", "Krokodil", "Krokodyl"),
                CreatureType.BEAST,
            ),
            SrdSpecies(
                SrdName("Орёл", "Eagle", "Águila", "Águia", "Adler", "Orzeł"),
                CreatureType.BEAST,
            ),
            SrdSpecies(
                SrdName("Сова", "Owl", "Búho", "Coruja", "Eule", "Sowa"),
                CreatureType.BEAST,
            ),
            SrdSpecies(
                SrdName("Пегас", "Pegasus", "Pegaso", "Pégaso", "Pegasus", "Pegaz"),
                CreatureType.CELESTIAL,
            ),
            SrdSpecies(
                SrdName("Единорог", "Unicorn", "Unicornio", "Unicórnio", "Einhorn", "Jednorożec"),
                CreatureType.CELESTIAL,
            ),
            SrdSpecies(
                SrdName("Коатль", "Couatl", "Couatl", "Couatl", "Couatl", "Couatl"),
                CreatureType.CELESTIAL,
            ),
            SrdSpecies(
                SrdName(
                    "Оживлённые доспехи",
                    "Animated Armor",
                    "Armadura animada",
                    "Armadura animada",
                    "Belebte Rüstung",
                    "Ożywiona zbroja",
                ),
                CreatureType.CONSTRUCT,
            ),
            SrdSpecies(
                SrdName(
                    "Плотяной голем",
                    "Flesh Golem",
                    "Gólem de carne",
                    "Golem de carne",
                    "Fleischgolem",
                    "Golem z ciała",
                ),
                CreatureType.CONSTRUCT,
            ),
            SrdSpecies(
                SrdName(
                    "Каменный голем",
                    "Stone Golem",
                    "Gólem de piedra",
                    "Golem de pedra",
                    "Steingolem",
                    "Kamienny golem",
                ),
                CreatureType.CONSTRUCT,
            ),
            SrdSpecies(
                SrdName(
                    "Молодой красный дракон",
                    "Young Red Dragon",
                    "Dragón rojo joven",
                    "Dragão vermelho jovem",
                    "Junger roter Drache",
                    "Młody czerwony smok",
                ),
                CreatureType.DRAGON,
            ),
            SrdSpecies(
                SrdName("Виверна", "Wyvern", "Guiverno", "Serpe", "Lindwurm", "Wywerna"),
                CreatureType.DRAGON,
            ),
            SrdSpecies(
                SrdName(
                    "Огненный элементаль",
                    "Fire Elemental",
                    "Elemental de fuego",
                    "Elemental do fogo",
                    "Feuerelementar",
                    "Żywiołak ognia",
                ),
                CreatureType.ELEMENTAL,
            ),
            SrdSpecies(
                SrdName(
                    "Воздушный элементаль",
                    "Air Elemental",
                    "Elemental de aire",
                    "Elemental do ar",
                    "Luftelementar",
                    "Żywiołak powietrza",
                ),
                CreatureType.ELEMENTAL,
            ),
            SrdSpecies(
                SrdName(
                    "Земляной элементаль",
                    "Earth Elemental",
                    "Elemental de tierra",
                    "Elemental da terra",
                    "Erdelementar",
                    "Żywiołak ziemi",
                ),
                CreatureType.ELEMENTAL,
            ),
            SrdSpecies(
                SrdName(
                    "Водный элементаль",
                    "Water Elemental",
                    "Elemental de agua",
                    "Elemental da água",
                    "Wasserelementar",
                    "Żywiołak wody",
                ),
                CreatureType.ELEMENTAL,
            ),
            SrdSpecies(
                SrdName("Горгулья", "Gargoyle", "Gárgola", "Gárgula", "Gargyle", "Gargulec"),
                CreatureType.ELEMENTAL,
            ),
            SrdSpecies(
                SrdName("Спрайт", "Sprite", "Duendecillo", "Sprite", "Sprite", "Duszek"),
                CreatureType.FEY,
            ),
            SrdSpecies(
                SrdName("Дриада", "Dryad", "Dríade", "Dríade", "Dryade", "Driada"),
                CreatureType.FEY,
            ),
            SrdSpecies(
                SrdName("Сатир", "Satyr", "Sátiro", "Sátiro", "Satyr", "Satyr"),
                CreatureType.FEY,
            ),
            SrdSpecies(
                SrdName("Имп", "Imp", "Diablillo", "Diabrete", "Imp", "Imp"),
                CreatureType.FIEND,
            ),
            SrdSpecies(
                SrdName("Квазит", "Quasit", "Quasit", "Quasit", "Quasit", "Quasit"),
                CreatureType.FIEND,
            ),
            SrdSpecies(
                SrdName("Огр", "Ogre", "Ogro", "Ogro", "Oger", "Ogr"),
                CreatureType.GIANT,
            ),
            SrdSpecies(
                SrdName("Тролль", "Troll", "Trol", "Troll", "Troll", "Troll"),
                CreatureType.GIANT,
            ),
            SrdSpecies(
                SrdName(
                    "Холмовой великан",
                    "Hill Giant",
                    "Gigante de las colinas",
                    "Gigante da colina",
                    "Hügelriese",
                    "Wzgórzowy olbrzym",
                ),
                CreatureType.GIANT,
            ),
            SrdSpecies(
                SrdName("Гоблин", "Goblin", "Goblin", "Goblin", "Goblin", "Goblin"),
                CreatureType.HUMANOID,
            ),
            SrdSpecies(
                SrdName("Хобгоблин", "Hobgoblin", "Hobgoblin", "Hobgoblin", "Hobgoblin", "Hobgoblin"),
                CreatureType.HUMANOID,
            ),
            SrdSpecies(
                SrdName("Багбир", "Bugbear", "Osgo", "Bugbear", "Grottenschrat", "Niedźwieżuk"),
                CreatureType.HUMANOID,
            ),
            SrdSpecies(
                SrdName("Кобольд", "Kobold", "Kobold", "Kobold", "Kobold", "Kobold"),
                CreatureType.HUMANOID,
            ),
            SrdSpecies(
                SrdName("Орк", "Orc", "Orco", "Orc", "Ork", "Ork"),
                CreatureType.HUMANOID,
            ),
            SrdSpecies(
                SrdName("Гнолл", "Gnoll", "Gnoll", "Gnoll", "Gnoll", "Gnoll"),
                CreatureType.HUMANOID,
            ),
            SrdSpecies(
                SrdName("Людоящер", "Lizardfolk", "Hombre lagarto", "Homem-lagarto", "Echsenmensch", "Jaszczuroczłek"),
                CreatureType.HUMANOID,
            ),
            SrdSpecies(
                SrdName("Сахуагин", "Sahuagin", "Sahuagin", "Sahuagin", "Sahuagin", "Sahuagin"),
                CreatureType.HUMANOID,
            ),
            SrdSpecies(
                SrdName("Бандит", "Bandit", "Bandido", "Bandido", "Bandit", "Bandyta"),
                CreatureType.HUMANOID,
            ),
            SrdSpecies(
                SrdName("Культист", "Cultist", "Sectario", "Cultista", "Kultist", "Kultysta"),
                CreatureType.HUMANOID,
            ),
            SrdSpecies(
                SrdName("Стражник", "Guard", "Guardia", "Guarda", "Wache", "Strażnik"),
                CreatureType.HUMANOID,
            ),
            SrdSpecies(
                SrdName("Головорез", "Thug", "Matón", "Brutamontes", "Schläger", "Zbir"),
                CreatureType.HUMANOID,
            ),
            SrdSpecies(
                SrdName("Разведчик", "Scout", "Batidor", "Batedor", "Kundschafter", "Zwiadowca"),
                CreatureType.HUMANOID,
            ),
            SrdSpecies(
                SrdName("Шпион", "Spy", "Espía", "Espião", "Spion", "Szpieg"),
                CreatureType.HUMANOID,
            ),
            SrdSpecies(
                SrdName("Убийца", "Assassin", "Asesino", "Assassino", "Assassine", "Zabójca"),
                CreatureType.HUMANOID,
            ),
            SrdSpecies(
                SrdName("Рыцарь", "Knight", "Caballero", "Cavaleiro", "Ritter", "Rycerz"),
                CreatureType.HUMANOID,
            ),
            SrdSpecies(
                SrdName("Маг", "Mage", "Mago", "Mago", "Magier", "Mag"),
                CreatureType.HUMANOID,
            ),
            SrdSpecies(
                SrdName("Простолюдин", "Commoner", "Plebeyo", "Plebeu", "Gemeiner", "Wieśniak"),
                CreatureType.HUMANOID,
            ),
            SrdSpecies(
                SrdName("Совомедведь", "Owlbear", "Osolechuza", "Urso-coruja", "Eulenbär", "Sowoniedźwiedź"),
                CreatureType.MONSTROSITY,
            ),
            SrdSpecies(
                SrdName("Мимик", "Mimic", "Mímico", "Mímico", "Mimik", "Mimik"),
                CreatureType.MONSTROSITY,
            ),
            SrdSpecies(
                SrdName("Василиск", "Basilisk", "Basilisco", "Basilisco", "Basilisk", "Bazyliszek"),
                CreatureType.MONSTROSITY,
            ),
            SrdSpecies(
                SrdName("Гарпия", "Harpy", "Arpía", "Harpia", "Harpyie", "Harpia"),
                CreatureType.MONSTROSITY,
            ),
            SrdSpecies(
                SrdName("Мантикора", "Manticore", "Mantícora", "Mantícora", "Mantikor", "Mantykora"),
                CreatureType.MONSTROSITY,
            ),
            SrdSpecies(
                SrdName("Минотавр", "Minotaur", "Minotauro", "Minotauro", "Minotaurus", "Minotaur"),
                CreatureType.MONSTROSITY,
            ),
            SrdSpecies(
                SrdName("Медуза", "Medusa", "Medusa", "Medusa", "Medusa", "Meduza"),
                CreatureType.MONSTROSITY,
            ),
            SrdSpecies(
                SrdName(
                    "Ржавый монстр",
                    "Rust Monster",
                    "Monstruo corrosivo",
                    "Monstro da ferrugem",
                    "Rostmonster",
                    "Potwór rdzy",
                ),
                CreatureType.MONSTROSITY,
            ),
            SrdSpecies(
                SrdName(
                    "Желатиновый куб",
                    "Gelatinous Cube",
                    "Cubo gelatinoso",
                    "Cubo gelatinoso",
                    "Gallertwürfel",
                    "Galaretowaty sześcian",
                ),
                CreatureType.OOZE,
            ),
            SrdSpecies(
                SrdName("Серая слизь", "Gray Ooze", "Cieno gris", "Gosma cinzenta", "Grauer Schleim", "Szary szlam"),
                CreatureType.OOZE,
            ),
            SrdSpecies(
                SrdName("Охровое желе", "Ochre Jelly", "Jalea ocre", "Geleia ocre", "Ockergallert", "Ochrowa galareta"),
                CreatureType.OOZE,
            ),
            SrdSpecies(
                SrdName("Трент", "Treant", "Ent", "Ent", "Baumhirte", "Drzewiec"),
                CreatureType.PLANT,
            ),
            SrdSpecies(
                SrdName(
                    "Ползучий курган",
                    "Shambling Mound",
                    "Montículo andante",
                    "Monte errante",
                    "Wandelnder Hügel",
                    "Kroczący kopiec",
                ),
                CreatureType.PLANT,
            ),
            SrdSpecies(
                SrdName("Скелет", "Skeleton", "Esqueleto", "Esqueleto", "Skelett", "Szkielet"),
                CreatureType.UNDEAD,
            ),
            SrdSpecies(
                SrdName("Зомби", "Zombie", "Zombi", "Zumbi", "Zombie", "Zombie"),
                CreatureType.UNDEAD,
            ),
            SrdSpecies(
                SrdName("Гуль", "Ghoul", "Necrófago", "Carniçal", "Ghul", "Ghul"),
                CreatureType.UNDEAD,
            ),
            SrdSpecies(
                SrdName("Призрак", "Ghost", "Fantasma", "Fantasma", "Geist", "Duch"),
                CreatureType.UNDEAD,
            ),
            SrdSpecies(
                SrdName("Умертвие", "Wight", "Tumulario", "Aparição", "Grabunhold", "Upiór"),
                CreatureType.UNDEAD,
            ),
            SrdSpecies(
                SrdName("Вампир", "Vampire", "Vampiro", "Vampiro", "Vampir", "Wampir"),
                CreatureType.UNDEAD,
            ),
        )
}
