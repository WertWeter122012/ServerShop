package app.tests;


import com.ServerShop.app.models.Equipment;
import org.junit.Assert;
import org.junit.Test;

/**
 * Unit tests for the Equipment model getters and setters.
 */
public class EquipmentTest {

    /**
     * Equipment name must be stored and returned unchanged.
     */
    @Test
    public void testSetName() {
        System.out.println("Testing Equipment.setName/getName: equipment name is stored and returned unchanged");
        Equipment equipment = new Equipment();
        equipment.setName("Huawei FusionServer 2288H");
        Assert.assertEquals("Huawei FusionServer 2288H", equipment.getName());
    }

    /**
     * Base price must be stored and returned unchanged.
     */
    @Test
    public void testSetBasePrice() {
        System.out.println("Testing Equipment.setBasePrice/getBasePrice: price 520000.0 is stored and returned without loss (precision 0.001)");
        Equipment equipment = new Equipment();
        equipment.setBasePrice(520000.0);
        Assert.assertEquals(520000.0, equipment.getBasePrice(), 0.001);
    }

    /**
     * Category must be stored and returned unchanged.
     */
    @Test
    public void testSetCategory() {
        System.out.println("Testing Equipment.setCategory/getCategory: category is stored and returned unchanged");
        Equipment equipment = new Equipment();
        equipment.setCategory("Servers");
        Assert.assertEquals("Servers", equipment.getCategory());
    }
}