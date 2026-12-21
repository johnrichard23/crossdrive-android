package com.crossdrivemissions.crossdrive.networking

/**
 * Debug-only canned server replies matching iOS SampleStub.swift (Constitution §6 & §7).
 */
internal object SampleStubData {
    fun pledgeReplyJson(
        requestBody: String?,
        json: kotlinx.serialization.json.Json,
    ): String {
        val request =
            runCatching { json.decodeFromString<CreatePledgeRequestDto>(requestBody.orEmpty()) }
                .getOrNull()
        val frequency = request?.frequency ?: "monthly"
        val amountMinor = request?.amountMinor ?: 80_000L
        return """
            {
              "reference": "CD-0142",
              "gcashNumber": "0917 123 4567",
              "accountName": "CrossDrive Missions",
              "bankName": "BPI",
              "bankAccount": "1234 5678 90",
              "frequency": "$frequency",
              "amountMinor": $amountMinor
            }
            """.trimIndent()
    }

    private val storyPageOneItems: List<String> =
        listOf(
            """
            {
              "id": "behia-story",
              "kind": "trip",
              "title": "Kwento ng Behia",
              "summary": "A weekend on Bagatao: songs in the chapel yard, meals with the families, and a film the kids made themselves.",
              "byline": "The CrossDrive team, from the last trip to Behia",
              "publishedAt": "2026-11-20T08:00:00Z",
              "paragraphs": [
                "We left Magallanes before sunrise. By mid-morning the chapel yard was full of kids learning songs, and the families had started cooking for everyone.",
                "After lunch we sat with the families and listened. The older kids showed us around the island and told us what they hope for.",
                "On the last night the kids showed the film they made. Everyone stayed to watch it twice."
              ],
              "quote": "Salamat, Behia.",
              "quoteCaption": "The last line of the film the kids made",
              "filmCredit": "Made by the youth of Behia.",
              "media": [
                {"id": "b1", "kind": "photo", "hasConsent": true, "url": "https://images.pexels.com/photos/1739842/pexels-photo-1739842.jpeg?auto=compress&w=900"},
                {"id": "b2", "kind": "photo", "hasConsent": true, "url": "https://images.pexels.com/photos/23499309/pexels-photo-23499309.jpeg?auto=compress&w=900"},
                {"id": "b3", "kind": "photo", "hasConsent": true, "url": "https://images.pexels.com/photos/13011294/pexels-photo-13011294.jpeg?auto=compress&w=900"},
                {"id": "b4", "kind": "photo", "hasConsent": true, "url": "https://images.pexels.com/photos/13040204/pexels-photo-13040204.jpeg?auto=compress&w=900"},
                {"id": "behia-film", "kind": "video", "hasConsent": true, "url": "https://www.facebook.com/profile.php?id=61555548324105", "thumbnailURL": "https://images.pexels.com/photos/1739842/pexels-photo-1739842.jpeg?auto=compress&w=900"}
              ],
              "nextTrip": {
                "id": "behia",
                "kind": "trip",
                "title": "Behia Mission Trip",
                "place": "Bagatao Island",
                "startsAt": "2026-12-11T22:00:00Z",
                "endsAt": "2026-12-14T10:00:00Z",
                "status": "open",
                "registeredCount": 22,
                "heroImageURL": "https://images.pexels.com/photos/23499309/pexels-photo-23499309.jpeg?auto=compress&w=600"
              }
            }
            """.trimIndent(),
            """
            {
              "id": "behia-film-story",
              "kind": "trip",
              "title": "The film from Behia",
              "summary": "Made by the youth of Behia.",
              "publishedAt": "2026-11-19T08:00:00Z",
              "media": [
                {"id": "behia-film", "kind": "video", "hasConsent": true, "url": "https://www.facebook.com/profile.php?id=61555548324105", "thumbnailURL": "https://images.pexels.com/photos/1739842/pexels-photo-1739842.jpeg?auto=compress&w=900"}
              ]
            }
            """.trimIndent(),
            """
            {
              "id": "behia-photos",
              "kind": "trip",
              "title": "A day with the kids of Bagatao",
              "summary": "Shared with the families' consent",
              "publishedAt": "2026-11-18T08:00:00Z",
              "paragraphs": [
                "Placeholder: the kids met us at the shore and walked us to the chapel. They sang the songs they learned last year and taught us two new ones.",
                "Placeholder: in the afternoon we played games and read Bible stories under the trees. The parents asked us to come back before the school year starts."
              ],
              "media": [
                {"id": "b1", "kind": "photo", "hasConsent": true, "url": "https://images.pexels.com/photos/1739842/pexels-photo-1739842.jpeg?auto=compress&w=900"},
                {"id": "b2", "kind": "photo", "hasConsent": true, "url": "https://images.pexels.com/photos/23499309/pexels-photo-23499309.jpeg?auto=compress&w=900"},
                {"id": "b3", "kind": "photo", "hasConsent": true, "url": "https://images.pexels.com/photos/13011294/pexels-photo-13011294.jpeg?auto=compress&w=900"},
                {"id": "b4", "kind": "photo", "hasConsent": true, "url": "https://images.pexels.com/photos/13040204/pexels-photo-13040204.jpeg?auto=compress&w=900"}
              ]
            }
            """.trimIndent(),
            """
            {
              "id": "conference",
              "kind": "conference",
              "title": "Crossdrive Missions Conference",
              "summary": "What we heard and brought back.",
              "publishedAt": "2026-10-02T08:00:00Z",
              "paragraphs": [
                "Placeholder: two days of talks from missionaries who serve in the islands. We heard how the churches there started and what they need most this year.",
                "Placeholder: on the last day each team shared one thing to bring home. Most chose to pray every week for one island and to visit it before the year ends."
              ],
              "media": [
                {"id": "c1", "kind": "photo", "hasConsent": true, "url": "https://images.pexels.com/photos/16934870/pexels-photo-16934870.jpeg?auto=compress&w=900"},
                {"id": "c2", "kind": "photo", "hasConsent": true, "url": "https://images.pexels.com/photos/38186695/pexels-photo-38186695.jpeg?auto=compress&w=900"},
                {"id": "c3", "kind": "photo", "hasConsent": true, "url": "https://images.pexels.com/photos/13011294/pexels-photo-13011294.jpeg?auto=compress&w=900"}
              ]
            }
            """.trimIndent(),
        )

    private val storyPageTwoItems: List<String> =
        listOf(
            """
            {
              "id": "camp-story",
              "kind": "camp",
              "title": "Young Missionaries Camp",
              "summary": "Three days of worship, teaching and games.",
              "publishedAt": "2026-03-01T08:00:00Z",
              "paragraphs": [
                "Placeholder: three days of worship, teaching and games for the youth of four churches. Every morning started with songs, then a short talk and small groups.",
                "Placeholder: in the afternoons the campers played games by the beach and helped cook dinner. On the last night many of them shared what God had shown them."
              ],
              "media": [
                {"id": "y1", "kind": "photo", "hasConsent": true, "url": "https://images.pexels.com/photos/33714873/pexels-photo-33714873.jpeg?auto=compress&w=900"}
              ]
            }
            """.trimIndent(),
        )

    fun storiesPageJson(cursor: String?): String {
        val isSecondPage = cursor == "page-2"
        val items = (if (isSecondPage) storyPageTwoItems else storyPageOneItems).joinToString(",")
        val next = if (isSecondPage) "null" else "\"page-2\""
        return """{"items":[$items],"nextCursor":$next}"""
    }

    fun storyDetailJson(
        id: String,
        json: kotlinx.serialization.json.Json,
    ): String? =
        (storyPageOneItems + storyPageTwoItems).firstOrNull { raw ->
            runCatching { json.decodeFromString<StoryDto>(raw).id }.getOrNull() == id
        }

    val ministriesJson: String =
        """
        [
          {
            "id": "bible-studies",
            "kind": "bibleStudy",
            "name": "Gatbo",
            "schedule": "Every week",
            "place": "Bacon, Sorsogon City",
            "summary": "We visit a community each week and study the Bible in their place.",
            "imageURL": "https://images.pexels.com/photos/13011294/pexels-photo-13011294.jpeg?auto=compress&w=800",
            "photos": [
              "https://images.pexels.com/photos/13011294/pexels-photo-13011294.jpeg?auto=compress&w=600",
              "https://images.pexels.com/photos/38186695/pexels-photo-38186695.jpeg?auto=compress&w=400",
              "https://images.pexels.com/photos/16934870/pexels-photo-16934870.jpeg?auto=compress&w=400"
            ]
          },
          {
            "id": "community-2",
            "kind": "bibleStudy",
            "name": "San Isidro",
            "schedule": "Every week",
            "place": "Katorse, Sorsogon",
            "summary": "We visit a community each week and study the Bible in their place.",
            "photos": [
              "https://images.pexels.com/photos/16934870/pexels-photo-16934870.jpeg?auto=compress&w=600",
              "https://images.pexels.com/photos/13011294/pexels-photo-13011294.jpeg?auto=compress&w=400",
              "https://images.pexels.com/photos/38186695/pexels-photo-38186695.jpeg?auto=compress&w=400"
            ]
          },
          {
            "id": "community-3",
            "kind": "bibleStudy",
            "name": "Cambulaga",
            "schedule": "Every week",
            "place": "Sorsogon City",
            "summary": "We visit a community each week and study the Bible in their place.",
            "photos": [
              "https://images.pexels.com/photos/38186695/pexels-photo-38186695.jpeg?auto=compress&w=600",
              "https://images.pexels.com/photos/16934870/pexels-photo-16934870.jpeg?auto=compress&w=400",
              "https://images.pexels.com/photos/13011294/pexels-photo-13011294.jpeg?auto=compress&w=400"
            ]
          },
          {
            "id": "school-fund",
            "kind": "school",
            "name": "School fund",
            "schedule": "Every month",
            "place": "Gatbo and Bacon",
            "summary": "Your gift pays school fees, jeepney fare and notebooks for kids in Gatbo and Bacon.",
            "imageURL": "https://images.pexels.com/photos/13040204/pexels-photo-13040204.jpeg?auto=compress&w=800",
            "fund": {
              "kidsPaid": 12,
              "kidsGoal": 20,
              "raised": {"amountMinor": 9600000, "currency": "PHP"},
              "goal": {"amountMinor": 16000000, "currency": "PHP"},
              "costs": [
                {"title": "School fees", "amount": {"amountMinor": 45000, "currency": "PHP"}},
                {"title": "Jeepney fare to school", "amount": {"amountMinor": 25000, "currency": "PHP"}},
                {"title": "Notebooks and pens", "amount": {"amountMinor": 10000, "currency": "PHP"}}
              ]
            }
          },
          {
            "id": "farming",
            "kind": "skill",
            "name": "Farming",
            "partner": "Bro. Jonathan & family",
            "summary": "Grow food for the family.",
            "imageURL": "https://images.pexels.com/photos/7658774/pexels-photo-7658774.jpeg?auto=compress&w=600"
          },
          {
            "id": "crochet",
            "kind": "skill",
            "name": "Crochet",
            "partner": "Studio_rae",
            "summary": "Make things to sell.",
            "imageURL": "https://images.pexels.com/photos/3945638/pexels-photo-3945638.jpeg?auto=compress&w=600"
          },
          {
            "id": "mental-health",
            "kind": "skill",
            "name": "Mental health awareness",
            "partner": "Love Project",
            "summary": "Know the signs, and where to get help.",
            "imageURL": "https://images.pexels.com/photos/5711170/pexels-photo-5711170.jpeg?auto=compress&w=600"
          }
        ]
        """.trimIndent()

    fun ministryDetailJson(
        id: String,
        json: kotlinx.serialization.json.Json,
    ): String? {
        val list =
            runCatching { json.decodeFromString<List<MinistryDto>>(ministriesJson) }
                .getOrNull() ?: return null
        val ministry = list.firstOrNull { it.id == id } ?: return null
        val ministryJson = json.encodeToString(MinistryDto.serializer(), ministry)
        return """
            {
              "ministry": $ministryJson,
              "photos": [
                {"url": "https://images.pexels.com/photos/13011294/pexels-photo-13011294.jpeg?auto=compress&w=500", "caption": "Reading the Bible together"},
                {"url": "https://images.pexels.com/photos/38186695/pexels-photo-38186695.jpeg?auto=compress&w=500", "caption": "Sharing a meal with the families"},
                {"url": "https://images.pexels.com/photos/13040204/pexels-photo-13040204.jpeg?auto=compress&w=500", "caption": "Children from the community"},
                {"url": "https://images.pexels.com/photos/16934870/pexels-photo-16934870.jpeg?auto=compress&w=500", "caption": "Families we visit"}
              ],
              "updates": [
                {"id": "u1", "postedAt": "2026-11-09T02:00:00Z", "text": "We finished the study on Psalm 23 with 14 families in Gatbo.", "imageURL": "https://images.pexels.com/photos/13011294/pexels-photo-13011294.jpeg?auto=compress&w=200"},
                {"id": "u2", "postedAt": "2026-11-02T02:00:00Z", "text": "Eight new families joined us this week. Thank you for praying.", "imageURL": "https://images.pexels.com/photos/38186695/pexels-photo-38186695.jpeg?auto=compress&w=200"}
              ],
              "prayer": {"id": "p1", "body": "For the families we visit this week.", "prayedCount": 31},
              "need": {
                "title": "Bibles and a place to meet for the studies",
                "raised": {"amountMinor": 1200000, "currency": "PHP"},
                "goal": {"amountMinor": 3000000, "currency": "PHP"}
              }
            }
            """.trimIndent()
    }

    val prayerFeedJson: String =
        """
        {
          "today": {
            "id": "pray-behia-seas",
            "tag": "For the Behia trip",
            "prayedCount": 48,
            "body": "Safe seas for the boat to Bagatao on Saturday morning."
          },
          "nation": {
            "id": "jp-tausug-today",
            "name": "Tausug",
            "country": "Philippines",
            "population": 1300000,
            "percentEvangelical": 0.1,
            "photoURL": "https://joshuaproject.net/assets/media/profiles/photos/p15394.jpg",
            "photoLicensed": false,
            "photoCredit": "Joshua Project",
            "readMoreURL": "https://joshuaproject.net/people_groups/15394/RP",
            "prayedCount": 12,
            "summary": "The Tausug are a Muslim people of the Sulu Archipelago in the southern Philippines, known as the people of the current. Most live by fishing, trade and farming. This text is a stand-in until the server sends Joshua Project's profile.",
            "religion": "Islam",
            "language": "Tausug",
            "bibleStatus": "Stand-in until the server sends it",
            "prayerPoints": [
              "Pray for Tausug believers to stand firm and share Jesus with their families.",
              "Pray for peace and safety across the Sulu islands.",
              "Pray for the Bible and Christian radio in Tausug to reach many homes."
            ]
          },
          "requests": [
            {
              "id": "pray-gatbo-families",
              "tag": "Community Bible studies",
              "prayedCount": 31,
              "body": "The families we visit this week.",
              "postedAt": "2026-12-21T04:00:00Z"
            },
            {
              "id": "pray-joy-mother",
              "prayedCount": 19,
              "body": "Joy's mother has surgery on Monday. Pray it goes well, and that she isn't afraid going in.",
              "postedAt": "2026-12-19T06:00:00Z"
            },
            {
              "id": "pray-school-fund",
              "tag": "School fund",
              "prayedCount": 7,
              "body": "Eight more kids to pay for this school year.",
              "postedAt": "2026-12-12T06:00:00Z"
            }
          ]
        }
        """.trimIndent()

    val homeJson: String =
        """
        {
          "nextTrip": {
            "event": {
              "id": "behia",
              "kind": "trip",
              "title": "Behia Mission Trip",
              "place": "Bagatao Island",
              "travelTime": "1 hr by boat",
              "startsAt": "2026-12-11T22:00:00Z",
              "endsAt": "2026-12-14T10:00:00Z",
              "fee": {"amountMinor": 150000, "currency": "PHP"},
              "capacity": 34,
              "registeredCount": 22,
              "status": "open",
              "heroImageURL": "https://images.pexels.com/photos/23499309/pexels-photo-23499309.jpeg?auto=compress&w=600"
            },
            "fromPlace": "Magallanes",
            "ready": true
          },
          "latestStory": {
            "id": "behia-story",
            "title": "Kwento ng Behia",
            "quote": "Salamat, Behia.",
            "madeBy": "Made by the youth of Behia",
            "imageURL": "https://images.pexels.com/photos/1739842/pexels-photo-1739842.jpeg?auto=compress&w=900",
            "filmURL": "https://www.facebook.com/profile.php?id=61555548324105",
            "hasConsent": true
          },
          "earlierStories": [
            {
              "id": "behia-photos",
              "kind": "trip",
              "title": "A day with the kids of Bagatao",
              "imageURL": "https://images.pexels.com/photos/1739842/pexels-photo-1739842.jpeg?auto=compress&w=400",
              "hasConsent": true
            },
            {
              "id": "conference",
              "kind": "conference",
              "title": "Crossdrive Missions Conference",
              "imageURL": "https://images.pexels.com/photos/16934870/pexels-photo-16934870.jpeg?auto=compress&w=400",
              "hasConsent": true
            },
            {
              "id": "camp-story",
              "kind": "camp",
              "title": "Young Missionaries Camp",
              "imageURL": "https://images.pexels.com/photos/33714873/pexels-photo-33714873.jpeg?auto=compress&w=400",
              "hasConsent": true
            }
          ]
        }
        """.trimIndent()

    val eventsJson: String =
        """
        [
          {
            "id": "behia",
            "kind": "trip",
            "title": "Behia Mission Trip",
            "place": "Bagatao Island",
            "travelTime": "1 hr by boat",
            "startsAt": "2026-12-11T22:00:00Z",
            "endsAt": "2026-12-14T10:00:00Z",
            "fee": {"amountMinor": 150000, "currency": "PHP"},
            "capacity": 34,
            "registeredCount": 22,
            "status": "open",
            "heroImageURL": "https://images.pexels.com/photos/23499309/pexels-photo-23499309.jpeg?auto=compress&w=800"
          },
          {
            "id": "camp-feb",
            "kind": "camp",
            "title": "Young Missionaries Camp",
            "place": "Venue to be announced",
            "startsAt": "2027-02-19T22:00:00Z",
            "endsAt": "2027-02-22T04:00:00Z",
            "fee": {"amountMinor": 100000, "currency": "PHP"},
            "capacity": 30,
            "registeredCount": 12,
            "status": "open",
            "heroImageURL": "https://images.pexels.com/photos/33714873/pexels-photo-33714873.jpeg?auto=compress&w=800"
          }
        ]
        """.trimIndent()

    fun eventDetailJson(id: String): String? =
        when (id) {
            "behia" -> behiaDetailJson(id = id)
            "behia-going" ->
                behiaDetailJson(
                    id = id,
                    registrationJson = GOING_ME_JSON,
                    meetupJson = BEHIA_MEETUP_JSON,
                )
            "behia-full" -> behiaDetailJson(id = id, status = "full", registered = 34)
            "bulan" -> BULAN_DETAIL_JSON
            "camp-feb" -> CAMP_DETAIL_JSON
            else -> null
        }

    private fun behiaDetailJson(
        id: String,
        status: String = "open",
        registered: Int = 22,
        registrationJson: String = "",
        meetupJson: String = "",
    ): String =
        """
        {
          "event": {
            "id": "$id",
            "kind": "trip",
            "title": "Behia Mission Trip",
            "place": "Bagatao Island",
            "travelTime": "1 hr by boat",
            "startsAt": "2026-12-11T22:00:00Z",
            "endsAt": "2026-12-14T10:00:00Z",
            "fee": {"amountMinor": 150000, "currency": "PHP"},
            "capacity": 34,
            "registeredCount": $registered,
            "status": "$status",
            "heroImageURL": "https://images.pexels.com/photos/23499309/pexels-photo-23499309.jpeg?auto=compress&w=1200"
          },
          "summary": "Many families here have not heard the good news about Jesus yet.",
          "background": "Most families fish for a living. Children walk to school, and we visit yearly since 2023.",
          "people": 1200,
          "location": {
            "name": "Bagatao Island",
            "area": "Magallanes, Sorsogon",
            "latitude": 12.8075,
            "longitude": 123.8761
          },
          "covers": [
            {"id": "boat", "name": "Boat", "icon": "boat"},
            {"id": "meals", "name": "Meals", "icon": "meals"},
            {"id": "stay", "name": "Stay", "icon": "stay"}
          ],
          "notCovered": "fare to Magallanes and snacks",
          "roles": [
            {"id": "kids", "name": "Kids' camp", "summary": "Songs, stories and games", "icon": "kids", "slotsLeft": 3},
            {"id": "cooking", "name": "Cooking", "summary": "Cook and eat with the families", "icon": "cooking", "slotsLeft": 4},
            {"id": "film", "name": "Film crew", "summary": "Help local youth make a short film", "icon": "film", "slotsLeft": 2},
            {"id": "logistics", "name": "Logistics", "summary": "Boat, bags and the head count", "icon": "logistics", "slotsLeft": 0}
          ],
          "bringList": ["Bible and notebook", "Water bottle", "Towel and slippers", "Light rain jacket"],
          $WAIVER_AND_PAY_JSON
          $registrationJson
          $meetupJson
          "photos": []
        }
        """.trimIndent()

    private const val GOING_ME_JSON =
        """"me": {"status": "going", "waiverSigned": false, "paid": false},"""

    private const val BEHIA_MEETUP_JSON =
        """"meetup": {"point": "Magallanes port", "time": "5:30 AM"},"""

    private val WAIVER_AND_PAY_JSON =
        """
        "waiver": {
          "text": "[Placeholder waiver text pending CrossDrive copy.]"
        },
        "pay": {
          "gcash": "0917 000 0000"
        },
        """.trimIndent()

    private val CAMP_DETAIL_JSON =
        """
        {
          "event": {
            "id": "camp-feb",
            "kind": "camp",
            "title": "Young Missionaries Camp",
            "place": "Venue to be announced",
            "startsAt": "2027-02-19T22:00:00Z",
            "endsAt": "2027-02-22T04:00:00Z",
            "fee": {"amountMinor": 100000, "currency": "PHP"},
            "capacity": 30,
            "registeredCount": 12,
            "status": "open",
            "heroImageURL": "https://images.pexels.com/photos/33714873/pexels-photo-33714873.jpeg?auto=compress&w=1200"
          },
          "summary": "Three days of training for young people who want to serve in missions.",
          "background": "Sessions, worship and practice outreach, led by the CrossDrive team.",
          "covers": [
            {"id": "meals", "name": "Meals", "icon": "meals"},
            {"id": "stay", "name": "Stay", "icon": "stay"}
          ],
          "bringList": ["Bible and notebook", "Water bottle", "Clothes for three days"],
          $WAIVER_AND_PAY_JSON
          "photos": []
        }
        """.trimIndent()

    private val BULAN_DETAIL_JSON =
        """
        {
          "event": {
            "id": "bulan",
            "kind": "trip",
            "title": "Bulan Mission Trip",
            "place": "Bulan, Sorsogon",
            "travelTime": "2 hr by van",
            "startsAt": "2027-01-15T22:00:00Z",
            "endsAt": "2027-01-18T10:00:00Z",
            "fee": {"amountMinor": 120000, "currency": "PHP"},
            "capacity": 30,
            "registeredCount": 22,
            "status": "open"
          },
          "summary": "Many families here have not heard the good news about Jesus yet.",
          "background": "Most families farm rice and coconut, and the team has visited twice before.",
          "people": 800,
          "location": {
            "name": "Barangay Zone 5",
            "area": "Bulan, Sorsogon",
            "latitude": 12.6694,
            "longitude": 123.8756
          },
          "covers": [
            {"id": "van", "name": "Van", "icon": "van"},
            {"id": "meals", "name": "Meals", "icon": "meals"},
            {"id": "stay", "name": "Billeting", "icon": "stay"}
          ],
          "notCovered": "fare to Sorsogon City and snacks",
          "roles": [
            {"id": "kids", "name": "Kids' camp", "summary": "Songs, stories and games", "icon": "kids"},
            {"id": "health", "name": "Health help", "summary": "Checkups and vitamins", "icon": "health"}
          ],
          "bringList": ["Bible and notebook", "Water bottle", "Sleeping mat and pillow", "Insect repellent"],
          "photos": []
        }
        """.trimIndent()

    fun signInSuccessJson(email: String): String =
        """
        {
          "token": "stub-session-token",
          "user": {
            "id": "stub-user-1",
            "email": "$email",
            "name": "Joy Banares"
          }
        }
        """.trimIndent()

    fun sessionJson(email: String = "joy@example.com"): String =
        """
        {
          "user": {
            "id": "stub-user-1",
            "email": "$email",
            "name": "Joy Banares"
          }
        }
        """.trimIndent()
}
