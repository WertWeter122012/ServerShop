package app.tests;

import com.ServerShop.app.models.ContractItem;
import org.junit.Assert;
import org.junit.Test;


/**
 * Unit tests for the ContractItem model getters and setters.
 */
public class ContractItemTest {

    /**
     * Quantity must be stored and returned unchanged.
     */
    @Test
    public void testSetQuantity() {
        System.out.println("Testing ContractItem.setQuantity/getQuantity: quantity 3 is stored and returned unchanged");
        ContractItem item = new ContractItem();
        item.setQuantity(3);
        Assert.assertEquals(3, item.getQuantity());
    }

    /**
     * Discount must be stored and returned unchanged.
     */
    @Test
    public void testSetDiscount() {
        System.out.println("Testing ContractItem.setDiscount/getDiscount: discount 7.5 is stored and returned without loss (precision 0.001)");
        ContractItem item = new ContractItem();
        item.setDiscount(7.5);
        Assert.assertEquals(7.5, item.getDiscount(), 0.001);
    }
}