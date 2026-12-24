package id.laukpauk.ui.orders;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

import id.laukpauk.data.model.orders.BuyerTransaction;

public class PaymentPanelTest {

    @Test
    public void instructions_numbersTheStepsUnderTheTitle() {
        BuyerTransaction.PaymentInstructions i = new BuyerTransaction.PaymentInstructions();
        i.title = "Cara bayar QRIS";
        i.steps = Arrays.asList("Buka aplikasi bank", "Pindai kode", "Konfirmasi");
        assertEquals("Cara bayar QRIS\n1. Buka aplikasi bank\n2. Pindai kode\n3. Konfirmasi", PaymentPanel.instructions(i));
    }

    @Test
    public void instructions_emptyWithoutSteps() {
        assertEquals("", PaymentPanel.instructions(null));
        BuyerTransaction.PaymentInstructions i = new BuyerTransaction.PaymentInstructions();
        i.title = "Cara bayar";
        i.steps = Collections.emptyList();
        assertEquals("", PaymentPanel.instructions(i));
    }
}
