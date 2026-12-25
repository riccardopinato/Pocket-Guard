package com.riccardopinato.pocketguard.billing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BillingUiStateTest {
    @Test
    fun newerRequestsAndDisconnectInvalidateLateOfferCallbacks() {
        val sequence = OfferRequestSequence()
        val first = sequence.next()
        val second = sequence.next()
        assertFalse(sequence.isCurrent(first))
        assertTrue(sequence.isCurrent(second))
        sequence.next()
        assertFalse(sequence.isCurrent(second))
    }

    @Test
    fun onlyReadyAvailableOfferCanBePurchased() {
        val ready = BillingUiState(
            isPreview = false,
            isReady = true,
            isOfferLoading = false,
            priceText = "test price"
        )
        assertTrue(ready.canPurchase)
        assertFalse(ready.copy(isPending = true).canPurchase)
        assertFalse(ready.copy(isPro = true).canPurchase)
        assertFalse(ready.copy(isPreview = true).canPurchase)
        assertFalse(ready.copy(isReady = false).canPurchase)
        assertFalse(ready.copy(isOfferLoading = true).canPurchase)
        assertFalse(ready.copy(priceText = null).canPurchase)
        assertFalse(ready.copy(priceText = " ").canPurchase)
    }

    @Test
    fun missingOrInvalidOfferClearsPreviouslyDisplayedPrice() {
        val prior = BillingUiState(isPreview = false, isReady = true, priceText = "old price")
        for (candidate in listOf(
            AvailableBillingOffer.from(null, "new"),
            AvailableBillingOffer.from(" ", "new"),
            AvailableBillingOffer.from("token", null),
            AvailableBillingOffer.from("token", " ")
        )) {
            assertNull(candidate)
            val unavailable = prior.withOffer(candidate, "Unavailable")
            assertNull(unavailable.priceText)
            assertFalse(unavailable.isOfferLoading)
            assertEquals("Unavailable", unavailable.offerMessage)
            assertFalse(unavailable.canPurchase)
        }
        val error = prior.withOffer(null, "Failed")
        assertNull(error.priceText)
        assertEquals("Failed", error.offerMessage)
        assertFalse(error.canPurchase)
    }

    @Test
    fun newValidOfferReplacesPriceButDoesNotUnlockPending() {
        val pending = BillingUiState(isPreview = false, isReady = true, isPending = true, priceText = "old", offerMessage = "Unavailable previously", message = "Pending")
            .withOffer(AvailableBillingOffer.from("token", "new"), "Unavailable")
        assertEquals("new", pending.priceText)
        assertNull(pending.offerMessage)
        assertEquals("Pending", pending.message)
        assertFalse(pending.canPurchase)
        assertTrue(pending.copy(isPending = false).canPurchase)
    }
}
