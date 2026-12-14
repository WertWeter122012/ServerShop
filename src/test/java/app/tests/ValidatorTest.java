package app.tests;

import com.ServerShop.app.exceptions.ValidationException;
import com.ServerShop.app.util.Validator;
import org.junit.*;

/**
 * Unit tests for the Validator class.
 * Covers valid data and invalid data that must raise ValidationException.
 */
public class ValidatorTest {

    @BeforeClass
    public static void allTestsStarted() {
        System.out.println("=== Test suite started ===");
    }

    @AfterClass
    public static void allTestsFinished() {
        System.out.println("=== Test suite finished ===");
    }

    @Before
    public void testStarted() {
        System.out.println("[Test started]");
    }

    @After
    public void testFinished() {
        System.out.println("[Test finished]");
    }

    /**
     * Valid client data must pass validation without exceptions.
     */
    @Test
    public void testValidateClient() throws ValidationException {
        System.out.println("Testing Validator.validateClient: valid client data (company, contact, phone) — must pass without exception");
        Validator.validateClient("OOO TechnoService", "Ivanov Ivan Ivanovich", "+7 (964) 958-35-50");
    }

    /**
     * Empty company name must raise ValidationException.
     */
    @Test(expected = ValidationException.class)
    public void testValidateClientEmptyCompany() throws ValidationException {
        System.out.println("Testing Validator.validateClient: empty company name — must raise ValidationException");
        Validator.validateClient("", "Ivanov Ivan", "+7 (964) 958-35-50");
    }

    /**
     * Too short phone number must raise ValidationException.
     */
    @Test(expected = ValidationException.class)
    public void testValidateClientShortPhone() throws ValidationException {
        System.out.println("Testing Validator.validateClient: too short phone '123' — must raise ValidationException");
        Validator.validateClient("OOO Test", "Ivanov Ivan", "123");
    }

    /**
     * Valid equipment data must pass validation without exceptions.
     */
    @Test
    public void testValidateEquipment() throws ValidationException {
        System.out.println("Testing Validator.validateEquipment: valid equipment (name, price 450000.0, category) — must pass without exception");
        Validator.validateEquipment("Dell PowerEdge R740", "450000.0", "Servers");
    }

    /**
     * Negative price must raise ValidationException.
     */
    @Test(expected = ValidationException.class)
    public void testValidateEquipmentNegativePrice() throws ValidationException {
        System.out.println("Testing Validator.validateEquipment: negative price -500.0 — must raise ValidationException");
        Validator.validateEquipment("Server", "-500.0", "Servers");
    }

    /**
     * Valid lead data must pass validation without exceptions.
     */
    @Test
    public void testValidateLead() throws ValidationException {
        System.out.println("Testing Validator.validateLead: valid lead with status INTERESTED — must pass without exception");
        Validator.validateLead("OOO StartUp", "Kozlov Dmitry", "+7 903 123-45-67", "INTERESTED", false);
    }

    /**
     * Empty lead status must raise ValidationException.
     */
    @Test(expected = ValidationException.class)
    public void testValidateLeadEmptyStatus() throws ValidationException {
        System.out.println("Testing Validator.validateLead: empty lead status — must raise ValidationException");
        Validator.validateLead("OOO StartUp", "Kozlov Dmitry", "+7 903 123-45-67", "", false);
    }

    /**
     * Valid contract dates must pass validation without exceptions.
     */
    @Test
    public void testValidateContract() throws ValidationException {
        System.out.println("Testing Validator.validateContract: valid dates (sign 15.03.2024, due 15.03.2025) — must pass without exception");
        Validator.validateContract("15.03.2024", "15.03.2025", "ACTIVE", false);
    }

    /**
     * Due date earlier than sign date must raise ValidationException.
     */
    @Test(expected = ValidationException.class)
    public void testValidateContractDueBeforeSign() throws ValidationException {
        System.out.println("Testing Validator.validateContract: due date earlier than sign date — must raise ValidationException");
        Validator.validateContract("10.02.2025", "01.01.2020", "ACTIVE", false);
    }
}