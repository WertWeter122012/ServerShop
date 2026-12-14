package app.tests;

import com.ServerShop.app.models.Client;
import org.junit.Assert;
import org.junit.Test;


/**
 * Unit tests for the Client model getters and setters.
 */
public class ClientTest {

    /**
     * Company name must be stored and returned unchanged.
     */
    @Test
    public void testSetNameCompany() {
        System.out.println("Testing Client.setNameCompany/getNameCompany: company name is stored and returned unchanged");
        Client client = new Client();
        client.setNameCompany("OOO SeverData");
        Assert.assertEquals("OOO SeverData", client.getNameCompany());
    }

    /**
     * Contact name must be stored and returned unchanged.
     */
    @Test
    public void testSetContactName() {
        System.out.println("Testing Client.setContactName/getContactName: contact name is stored and returned unchanged");
        Client client = new Client();
        client.setContactName("Gromov Artem Igorevich");
        Assert.assertEquals("Gromov Artem Igorevich", client.getContactName());
    }

    /**
     * Phone must be stored and returned unchanged.
     */
    @Test
    public void testSetPhone() {
        System.out.println("Testing Client.setPhone/getPhone: phone is stored and returned unchanged");
        Client client = new Client();
        client.setPhone("+7 (921) 445-18-02");
        Assert.assertEquals("+7 (921) 445-18-02", client.getPhone());
    }
}