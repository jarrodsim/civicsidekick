package com.civicsidekick.app.data

import com.civicsidekick.app.data.api.ApiClients
import com.civicsidekick.app.data.model.Representative

/**
 * Repository that fetches all representatives for a given state:
 * Governor (static) + Federal (GovTrack) + State (OpenStates) + Wikipedia enrichment.
 */
object RepsRepository {

    suspend fun findReps(zip: String): Result<List<Representative>> {
        return try {
            // Step 1: ZIP → State
            val stateCode = lookupState(zip) ?: return Result.failure(Exception("Invalid ZIP code"))

            // Step 2: Fetch all in parallel
            val federalDeferred = fetchFederalReps(stateCode)
            val stateDeferred = fetchStateLegislators(stateCode)
            val governor = GovernorData.getGovernor(stateCode)

            val allReps = mutableListOf<Representative>()

            // Add governor
            governor?.let { gov ->
                allReps.add(
                    Representative(
                        name = gov.name,
                        party = gov.party,
                        state = stateCode,
                        district = "",
                        chamber = "Governor",
                        level = "state",
                        phone = "",
                        website = "",
                        officeName = "Governor of $stateCode",
                        officeAddress = "",
                        photoUrl = "",
                        imageUrl = "",
                        bio = "",
                        title = "Governor"
                    )
                )
            }

            allReps.addAll(federalDeferred)
            allReps.addAll(stateDeferred)

            if (allReps.isEmpty()) {
                return Result.failure(Exception("No representatives found"))
            }

            // Step 3: Enrich with Wikipedia
            val enriched = enrichWithWikipedia(allReps)

            Result.success(enriched)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun lookupState(zip: String): String? {
        return try {
            val response = ApiClients.zippopotamApi.lookupZip(zip)
            response.places?.firstOrNull()?.stateAbbreviation
        } catch (e: Exception) {
            null
        }
    }

    private suspend fun fetchFederalReps(stateCode: String): List<Representative> {
        return try {
            val response = ApiClients.govTrackApi.getRoles(state = stateCode)
            response.objects.filter { it.person != null }.map { role ->
                val chamber = when (role.roleType) {
                    "senator" -> "U.S. Senate"
                    "representative" -> "U.S. House"
                    else -> "Government"
                }
                val party = when (role.party?.lowercase()) {
                    "democrat" -> "Democratic"
                    "republican" -> "Republican"
                    else -> role.party ?: "Unknown"
                }
                val fullName = role.person?.name
                    ?: "${role.person?.firstname ?: ""} ${role.person?.lastname ?: ""}".trim()
                val district = if (role.district != null && role.district.toIntOrNull() ?: 0 > 0) {
                    role.district
                } else if (role.roleType == "representative") {
                    "At Large"
                } else {
                    ""
                }

                Representative(
                    name = fullName,
                    party = party,
                    state = stateCode,
                    district = district,
                    chamber = chamber,
                    level = "federal",
                    phone = role.phone ?: "",
                    website = role.website ?: "",
                    officeName = role.titleLong ?: role.description ?: "",
                    officeAddress = role.extra?.office ?: "",
                    photoUrl = "",
                    imageUrl = "",
                    bio = "",
                    title = role.titleLong ?: role.description ?: "",
                    govtrackUrl = role.person?.link ?: ""
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private suspend fun fetchStateLegislators(stateCode: String): List<Representative> {
        return try {
            val stateLower = stateCode.lowercase()
            val page1 = ApiClients.openStatesApi.getPeople(stateLower, 1)
            val page2 = ApiClients.openStatesApi.getPeople(stateLower, 2)

            val allPeople = (page1.results + page2.results).distinctBy { it.name }

            allPeople.filter { person ->
                val org = person.currentRole?.orgClassification
                org == "upper" || org == "lower" || org == "legislature"
            }.map { person ->
                val role = person.currentRole ?: return@map null
                val chamber = when (role.orgClassification) {
                    "upper" -> "State Senate"
                    "lower" -> "State House"
                    "legislature" -> "City Council"
                    else -> "State Legislature"
                }
                val party = when (person.party?.lowercase()) {
                    "democrat" -> "Democratic"
                    "republican" -> "Republican"
                    else -> person.party ?: "Unknown"
                }

                Representative(
                    name = person.name,
                    party = party,
                    state = stateCode,
                    district = role.district ?: "",
                    chamber = chamber,
                    level = "state",
                    phone = "",
                    website = "",
                    officeName = role.title ?: "",
                    officeAddress = "",
                    photoUrl = person.image ?: "",
                    imageUrl = person.image ?: "",
                    bio = "",
                    title = role.title ?: "",
                    openstatesUrl = person.openstatesUrl ?: ""
                )
            }.filterNotNull()
        } catch (e: Exception) {
            emptyList()
        }
    }

    private suspend fun enrichWithWikipedia(reps: List<Representative>): List<Representative> {
        return reps.map { rep ->
            try {
                // Search Wikipedia
                val searchResponse = ApiClients.wikipediaApi.searchPerson(
                    search = "${rep.name} politician"
                )
                val searchResult = searchResponse.query?.search?.firstOrNull() ?: return@map rep
                val pageTitle = searchResult.title

                // Get page details
                val pageResponse = ApiClients.wikipediaApi.getPageDetails(titles = pageTitle)
                val page = pageResponse.query?.pages?.values?.firstOrNull() ?: return@map rep

                rep.copy(
                    imageUrl = page.thumbnail?.source ?: rep.imageUrl,
                    bio = page.extract ?: rep.bio,
                    wikipediaTitle = pageTitle
                )
            } catch (e: Exception) {
                rep
            }
        }
    }
}
