package io.skillia.it.view;

import io.github.bonigarcia.wdm.WebDriverManager;
import io.skillia.it.view.testutils.LoginUtility;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInfo;
import org.openqa.selenium.*;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.html5.LocalStorage;
import org.openqa.selenium.html5.WebStorage;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;

import java.util.ArrayList;
import java.util.List;

import static java.time.Duration.ofSeconds;
import static org.assertj.core.api.Assertions.assertThat;
import static org.openqa.selenium.support.ui.ExpectedConditions.*;

@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_CLASS)
// Reset the context before running the tests - sometimes the authentication context was not correctly initialized
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ViewsTest {
    private static final Logger logger = LoggerFactory.getLogger(ViewsTest.class);
    private static final String MAIN_USERNAME = "hugo.reyes";
    private final WebDriver driver;
    private final String loginUrl;
    private final String homeUrl;
    private final String baseUrl;

    @Autowired
    public ViewsTest(
        @Value("${local.server.port}") int localServerPort,
        @Value("${webdriver.headless}") String isHeadless,
        @Value("${webdriver.chrome.binary}") String chromeBinary
    ) {
        assertThat(localServerPort).isNotZero();
        this.baseUrl = "http://localhost:" + localServerPort;
        this.loginUrl = baseUrl + "/login";
        this.homeUrl = baseUrl + "/";
        logger.info("Using baseUrl '{}'", baseUrl);

        ChromeOptions chromeOptions = new ChromeOptions();
        if (Boolean.parseBoolean(isHeadless)) {
            String headlessArg = "--headless=new";
            chromeOptions.addArguments(headlessArg);
            logger.info("Headless arguments added {}", headlessArg);
        }
        if (chromeBinary != null && !chromeBinary.trim().isEmpty()) {
            chromeOptions.setBinary(chromeBinary);
            logger.info("Using specified chrome binary {}", chromeBinary);
        }
        WebDriverManager.chromiumdriver().setup();
        driver = new ChromeDriver(chromeOptions);
        driver.manage().timeouts()
            .implicitlyWait(ofSeconds(5))
            .pageLoadTimeout(ofSeconds(5))
            .scriptTimeout(ofSeconds(5));
    }

    @BeforeEach
    void setUp(TestInfo testInfo) {
        logger.info("Running test: {}", testInfo.getDisplayName());
    }

    @AfterEach
    void tearDown() {
        if (driver != null)
            driver.quit();
    }

    @Test
    void canLogInAndLogOut() {
        // Access the login page (and wait for the content to be rendered)
        getAndWaitUntilTitleIs(loginUrl, "Login");

        // Verify that the page title is correct
        assertThat(driver.getTitle()).isEqualTo("Login");

        // Get the login form elements
        WebElement loginForm = driver.findElement(By.tagName("vaadin-login-form"));
        WebElement usernameInputField = loginForm.findElement(By.cssSelector("input[name='username'"));
        WebElement passwordInputField = loginForm.findElement(By.cssSelector("input[name='password'"));
        WebElement submitButton = loginForm.findElement(By.cssSelector("vaadin-button[slot='submit'"));

        // Fill the login form and submit
        usernameInputField.click();
        usernameInputField.sendKeys(MAIN_USERNAME);
        passwordInputField.click();
        passwordInputField.sendKeys("1234");
        submitButton.click();

        // Wait for the page to load
        waitUntilTitleIs("Skillia");

        // Check that we are now on the home page
        assertThat(driver.getCurrentUrl()).isEqualTo(homeUrl);

        // Check some cookies

        Cookie jwtHeaderAndPayloadCookie = driver.manage()
            .getCookieNamed(LoginUtility.JWT_HEADER_AND_PAYLOAD_COOKIE_NAME);
        assertThat(jwtHeaderAndPayloadCookie.isHttpOnly()).isFalse();
        assertThat(jwtHeaderAndPayloadCookie.getValue()).matches("^[A-Za-z0-9_-]{2,}\\.[A-Za-z0-9_-]{2,}$");

        Cookie jwtSignatureCookie = driver.manage()
            .getCookieNamed(LoginUtility.JWT_SIGNATURE_COOKIE_NAME);
        assertThat(jwtSignatureCookie.isHttpOnly()).isTrue();
        assertThat(jwtSignatureCookie.getValue()).matches("^[A-Za-z0-9_-]{2,}$");

        // Step 2
        // Logout

        driver.findElement(By.cssSelector(".app-header #app-profile-element vaadin-menu-bar-button"))
            .click();   // Click the profile button to make the logout one available
        driver.findElement(By.id("app-logout-button"))
            .click();

        waitUntilTitleIs("Login");

        // Expect the auth cookies to be cleaned
        assertThat(driver.manage().getCookies())
            .filteredOn(c -> c.getName().equals(LoginUtility.JWT_HEADER_AND_PAYLOAD_COOKIE_NAME)
                || c.getName().equals(LoginUtility.JWT_SIGNATURE_COOKIE_NAME))
            .isEmpty();
    }

    @Test
    void canSwitchBetweenDarkAndLightTheme() {
        LoginUtility.doLogin(driver, loginUrl);
        getAndWaitUntilTitleIs(homeUrl, "Skillia");

        LocalStorage localStorage = ((WebStorage) driver).getLocalStorage();

        // Theme matches the preferred color scheme of the device (light/dark)

        JavascriptExecutor js = (JavascriptExecutor) driver;
        Boolean prefersDarkTheme = (Boolean) js.executeScript(
            "return window.matchMedia && window.matchMedia('(prefers-color-scheme: dark)').matches;");

        ColorScheme colorScheme = prefersDarkTheme ? ColorScheme.DARK : ColorScheme.LIGHT;

        assertThat(getHtmlRootElement().getAttribute("theme"))
            .isEqualTo(colorScheme.value);
        // Local storage property is not set initially
        assertThat(localStorage.getItem("app-theme"))
            .isNull();

        // Switch to the second theme
        clickSwitchTheme();
        colorScheme = colorScheme.toggle();
        new WebDriverWait(driver, ofSeconds(2))
            .until(attributeToBe(getHtmlRootElement(), "theme", colorScheme.value));
        assertThat(localStorage.getItem("app-theme")).isEqualTo(colorScheme.value);

        // And back to the preferred one
        clickSwitchTheme();
        colorScheme = colorScheme.toggle();
        new WebDriverWait(driver, ofSeconds(2))
            .until(attributeToBe(getHtmlRootElement(), "theme", colorScheme.value));
        assertThat(localStorage.getItem("app-theme")).isEqualTo(colorScheme.value);
    }

    @Test
    void hasHeaderAndCanNavigateToUserProfile() {
        LoginUtility.doLogin(driver, loginUrl);
        getAndWaitUntilTitleIs(homeUrl, "Skillia");

        WebElement appHeader = driver.findElement(By.className("app-header"));

        // Check the app banner
        assertThat(appHeader.findElement(By.tagName("h1")))
            .extracting(WebElement::getText)
            .isEqualTo("Skillia");

        // Check that some elements are there
        appHeader.findElements(By.tagName("vaadin-drawer-toggle"));
        appHeader.findElement(By.id("app-theme-switcher"));
        appHeader.findElement(By.id("app-profile-element"));

        // Click the profile button to make the profile navigation available
        driver.findElement(By.cssSelector(".app-header #app-profile-element vaadin-menu-bar-button"))
            .click();

        // Click the profile/user profile button
        WebElement profileButton = driver.findElement(By.id("app-my-profile-button"));
        profileButton.click();

        // Wait for navigation to complete
        new WebDriverWait(driver, ofSeconds(5), ofSeconds(1))
            .withMessage("Expecting to get redirected to the profile view")
            .until(d -> d.getCurrentUrl().contains("/profile"));

        assertThat(driver.getCurrentUrl()).contains("/profile/" + MAIN_USERNAME);
    }

    @Test
    void canNavigateToDrawerLinkSkillsMatrix() {
        DrawerLink drawerLink = DrawerLink.SKILLS_MATRIX;
        LoginUtility.doLogin(driver, loginUrl);
        getAndWaitUntilTitleIs(homeUrl, "Skillia");

        navigateUsingDrawerLink(drawerLink);

        // fill person-name-text-field
        WebElement personNameTextField = driver.findElement(By.id("person-name-text-field"));
        personNameTextField.click();
        personNameTextField.sendKeys("somebody");
        waitFor(1000); // Wait for filtering to complete
        personNameTextField.getShadowRoot().findElement(By.className("vaadin-field-container"))
            .findElement(By.id("clearButton")).click(); // Clear
        waitFor(1000);

        // fill skill-name-text-field
        WebElement skillNameTextField = driver.findElement(By.id("skill-name-text-field"));
        skillNameTextField.click();
        skillNameTextField.sendKeys("someskill");
        waitFor(1000);
        skillNameTextField.getShadowRoot().findElement(By.className("vaadin-field-container"))
            .findElement(By.id("clearButton")).click(); // Clear
        waitFor(1000);

        // Navigate to some profile by clicking the person name link
        WebElement firstPersonProfileLink = findFirstPersonProfileLink();
        String href = firstPersonProfileLink.getAttribute("href");
        assertThat(href).contains("profile/");
        logger.info("Found person link with text: \"{}\" and href: {}", firstPersonProfileLink.getText(), href);
        firstPersonProfileLink.click();
        waitUntilTitleIs("Profile");
    }

    // As long as the tabs are not lazy-loaded,
    // there's no coverage difference between clicking each different tab or not
    @Test
    void canViewAllTabsInSkillsManagement() {
        LoginUtility.doLogin(driver, loginUrl);
        getAndWaitUntilTitleIs(homeUrl, "Skillia");

        // Navigate to the Skills Management view
        navigateUsingDrawerLink(DrawerLink.SKILLS_MANAGEMENT);

        // Locate the vaadin-tab elements
        List<WebElement> tabs = driver.findElements(By.cssSelector("vaadin-tabs vaadin-tab"));

        // Verify that there are three tabs
        assertThat(tabs).hasSize(3);

        // Check "edit" and "delete" buttons dialogs (no real actions)
        for (WebElement tab : tabs) {
            logger.info("Clicking tab {}", tab.getText());
            // Click the tab
            tab.click();
            new WebDriverWait(driver, ofSeconds(2))
                .until(attributeToBe(tab, "selected", "true"));

            // Get the tab content
            String tabId = tab.getAttribute("id");
            WebElement tabContent = new WebDriverWait(driver, ofSeconds(2))
                .until(d -> d.findElement(By.cssSelector(
                    "vaadin-tabsheet vaadin-vertical-layout[tab='%s']".formatted(tabId))));
            assertThat(tabContent.isDisplayed()).isTrue();

            // Edit button -> dialog opens, close manually
            WebElement editButton = tabContent.findElement(By.cssSelector("vaadin-icon[icon='vaadin:edit']"));
            editButton.click();
            WebElement dialog = new WebDriverWait(driver, ofSeconds(2))
                .until(d -> d.findElement(By.tagName("vaadin-dialog-overlay")));
            assertThat(dialog.isDisplayed()).isTrue();
            WebElement editCancelButton = dialog.findElement(By.tagName("vaadin-button"));
            editCancelButton.click();
            new WebDriverWait(driver, ofSeconds(2))
                .until(ExpectedConditions.invisibilityOf(dialog));

            // Delete button -> dialog opens, close manually
            WebElement deleteButton = tabContent.findElement(By.cssSelector("vaadin-icon[icon='vaadin:trash']"));
            deleteButton.click();
            WebElement deleteDialog = new WebDriverWait(driver, ofSeconds(2))
                .until(d -> d.findElement(By.tagName("vaadin-confirm-dialog-overlay")));
            assertThat(deleteDialog.isDisplayed()).isTrue();
            WebElement deleteCancelButton = deleteDialog.findElement(By.tagName("vaadin-button"));
            deleteCancelButton.click();
            new WebDriverWait(driver, ofSeconds(8))
                .until(ExpectedConditions.invisibilityOf(deleteDialog));
        }

        // Create new object
        ArrayList<WebElement> tabsReversed = new ArrayList<>();
        tabs.forEach(tab -> tabsReversed.add(0, tab));
        for (WebElement tab : tabsReversed) {
            logger.info("Clicking tab {}", tab.getText());
            // Click the tab
            tab.click();
            new WebDriverWait(driver, ofSeconds(2))
                .until(attributeToBe(tab, "selected", "true"));

            // Get the tab content
            String tabId = tab.getAttribute("id");
            WebElement tabContent = new WebDriverWait(driver, ofSeconds(2))
                .until(d -> d.findElement(By.cssSelector(
                    "vaadin-tabsheet vaadin-vertical-layout[tab='%s']".formatted(tabId))));
            assertThat(tabContent.isDisplayed()).isTrue();

            // Click the button to add a new object, displaying a modal dialog
            WebElement addObjectButton = tabContent.findElement(By.cssSelector("vaadin-button[theme~='primary']"));
            addObjectButton.click();
            WebElement dialog = new WebDriverWait(driver, ofSeconds(2))
                .until(d -> d.findElement(By.tagName("vaadin-dialog-overlay")));
            assertThat(dialog.isDisplayed()).isTrue();

            // Fill some random data and click "Save" button
            WebElement mainTextField = dialog.findElement(By.tagName("vaadin-text-field"));
            mainTextField.click();
            mainTextField.sendKeys("Rnd " + System.currentTimeMillis());
            WebElement saveButton = dialog.findElement(By.cssSelector("vaadin-button[theme~='primary']"));
            saveButton.click(); // Dialog automatically closed
            new WebDriverWait(driver, ofSeconds(10))
                .until(ExpectedConditions.invisibilityOf(dialog));
        }
    }

    @Test
    void canViewAllTabsInSkillsAssignment() {
        LoginUtility.doLogin(driver, loginUrl);
        getAndWaitUntilTitleIs(homeUrl, "Skillia");

        // Navigate to the Skills Assignment view
        navigateUsingDrawerLink(DrawerLink.SKILLS_ASSIGNMENT);

        // Locate the vaadin-tab elements
        List<WebElement> tabs = driver.findElements(By.cssSelector("vaadin-tabs vaadin-tab"));

        // Verify that there are 2 tabs
        assertThat(tabs).hasSize(2);

        // Iterate through each tab and verify it can be selected
        List<WebElement> orderedTabs = new ArrayList<>();
        tabs.forEach(tab -> orderedTabs.add(0, tab));
        for (WebElement tab : orderedTabs) {
            logger.info("Clicking tab {}", tab.getText());
            // Click the tab
            tab.click();
            new WebDriverWait(driver, ofSeconds(2))
                .until(attributeToBe(tab, "selected", "true"));

            // Get the tab content
            String tabId = tab.getAttribute("id");
            WebElement tabContent = new WebDriverWait(driver, ofSeconds(2))
                .until(d -> d.findElement(By.cssSelector(
                    "vaadin-tabsheet vaadin-vertical-layout[tab='%s']".formatted(tabId))));
            assertThat(tabContent.isDisplayed()).isTrue();

            if (tab.getText().equals("By skill")) {
                // Open skill dropdown
                driver.findElement(By
                        .cssSelector("vaadin-combo-box[placeholder='Select a skill']"))
                    .click();
                // Select first item
                new WebDriverWait(driver, ofSeconds(2))
                    .until(d -> elementToBeClickable(By
                        .cssSelector("vaadin-combo-box-overlay vaadin-combo-box-item"))
                        .apply(driver))
                    .click();

                // Open people dropdown
                WebElement multiSelectPeople = driver.findElement(By
                    .cssSelector("vaadin-multi-select-combo-box[placeholder='Select people']"));
                multiSelectPeople.click();
                // Select first item
                new WebDriverWait(driver, ofSeconds(2))
                    .until(d -> elementToBeClickable(By
                        .cssSelector("vaadin-multi-select-combo-box-overlay vaadin-multi-select-combo-box-item"))
                        .apply(driver))
                    .click();
                // Close the dropdown
                multiSelectPeople.getShadowRoot().findElement(By.cssSelector("#toggleButton"))
                    .click();
            }

            // Select level
            new WebDriverWait(driver, ofSeconds(2))
                .until(elementToBeClickable(tabContent.findElement(By.cssSelector("vaadin-radio-button"))))
                .click();

            // Click the "Save" button
            WebElement saveButton = tabContent.findElement(By.cssSelector("vaadin-button"));
            saveButton.click();
        }
    }

    @Test
    void canViewAllTabsInDepartments() {
        LoginUtility.doLogin(driver, loginUrl);
        getAndWaitUntilTitleIs(homeUrl, "Skillia");

        // Navigate to the Departments view
        navigateUsingDrawerLink(DrawerLink.DEPARTMENTS);

        // Locate the vaadin-tab elements
        List<WebElement> tabs = driver.findElements(By.cssSelector("vaadin-tabs vaadin-tab"));

        // Verify that there are 2 tabs
        assertThat(tabs).hasSize(2);

        // Iterate through each tab and verify it can be selected
        for (WebElement tab : tabs) {
            // Click the tab
            tab.click();
            new WebDriverWait(driver, ofSeconds(2))
                .until(attributeToBe(tab, "selected", "true"));

            if (tab.getText().equals("Members rating")) {
                // Open dropdown
                WebElement departmentDropdown = driver.findElement(By.cssSelector("vaadin-combo-box"));
                departmentDropdown.click();
                // Select first item
                WebElement dropdownItem = new WebDriverWait(driver, ofSeconds(2))
                    .until(d -> elementToBeClickable(By
                        .cssSelector("vaadin-combo-box-overlay vaadin-combo-box-scroller vaadin-combo-box-item"))
                        .apply(driver));
                dropdownItem.click();
            }

            // Get the tab content
            String contentElement = tab.getText().equals("Skill groups") ? "vaadin-grid" : "vaadin-vertical-layout";
            String tabId = tab.getAttribute("id");
            WebElement tabContent = new WebDriverWait(driver, ofSeconds(2))
                .until(d -> d.findElement(By.cssSelector(
                    "vaadin-tabsheet %s[tab='%s']".formatted(contentElement, tabId))));
            assertThat(tabContent.isDisplayed()).isTrue();
        }
    }

    @Test
    void regularUserCannotAccessPrivilegedViews() {
        // Login as a regular user
        LoginUtility.doLogin(driver, loginUrl, "jacob.smith", "1234");

        // Fewer links on the drawer
        List<WebElement> drawerLinks = driver.findElements(By
            .cssSelector("vaadin-vertical-layout[slot='drawer'] a[router-link]"));
        assertThat(drawerLinks).hasSize(2);
        assertThat(drawerLinks).extracting(WebElement::getText)
            .containsExactlyInAnyOrder("My profile", "Skills Matrix");

        // Try to navigate to a privileged view
        for (DrawerLink viewLink : List.of(DrawerLink.SKILLS_ASSIGNMENT, DrawerLink.SKILLS_MANAGEMENT, DrawerLink.DEPARTMENTS)) {
            driver.get(baseUrl + viewLink.targetRoute);
            new WebDriverWait(driver, ofSeconds(5), ofSeconds(1))
                .until(d -> d.getCurrentUrl().contains(viewLink.targetRoute));

            WebElement accessDeniedMessage = driver.findElement(By
                .cssSelector("vaadin-vertical-layout.access-denied-container h1"));
            assertThat(accessDeniedMessage.getText()).isEqualTo("Access denied");
        }
    }

    // Helpers

    private void waitUntilTitleIs(String title) {
        logger.info("Waiting until the page title is '{}'", title);
        new WebDriverWait(driver, ofSeconds(5), ofSeconds(1)).until(titleIs(title));
    }

    private void getAndWaitUntilTitleIs(String url, String title) {
        logger.info("Accessing url '{}' to wait until the page title is '{}'", url, title);
        driver.get(url);
        waitUntilTitleIs(title);
    }

    private WebElement getHtmlRootElement() {
        return driver.findElement(By.tagName("html"));
    }

    private void clickSwitchTheme() {
        driver.findElement(By.id("app-theme-switcher"))
            .click();
    }

    private void navigateUsingDrawerLink(DrawerLink drawerLink) {
        // Click the drawer link
        WebElement drawerLinkElement = driver.findElement(By.id(drawerLink.htmlElementId));
        drawerLinkElement.click();

        // Wait for navigation to complete
        new WebDriverWait(driver, ofSeconds(5), ofSeconds(1))
            .withMessage("Expecting to get redirected to the correct view")
            .until(d -> d.getCurrentUrl().contains(drawerLink.targetRoute));
    }

    private WebElement findFirstPersonProfileLink() {
        return new WebDriverWait(driver, ofSeconds(5))
            .until(d -> {
                try {
                    WebElement link = d.findElement(By.cssSelector("vaadin-grid vaadin-grid-cell-content a[router-link]"));
                    if (!link.isDisplayed() || !link.isEnabled()) {
                        return null;
                    }
                    return link;
                } catch (StaleElementReferenceException | ElementNotInteractableException e) {
                    return null;
                }
            });
    }

    private static void waitFor(int millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AssertionError("Interrupted while waiting for UI updates", e);
        }
    }

    private enum ColorScheme {
        LIGHT("light"),
        DARK("dark");

        final String value;

        ColorScheme(String value) {
            this.value = value;
        }

        ColorScheme toggle() {
            return switch (this) {
                case LIGHT -> DARK;
                case DARK -> LIGHT;
            };
        }
    }

    private enum DrawerLink {
        MY_PROFILE("my-profile", "/profile/%s"),
        SKILLS_MATRIX("skills-matrix", "/skillsmatrix"),
        SKILLS_ASSIGNMENT("skills-assignment", "/skillsassignment"),
        SKILLS_MANAGEMENT("skills-management", "/skillsmanagement"),
        DEPARTMENTS("departments", "/departments");

        final String htmlElementId;
        final String targetRoute;

        DrawerLink(String htmlElementIdSuffix, String targetRoute) {
            this.htmlElementId = "drawer-link-" + htmlElementIdSuffix;
            this.targetRoute = targetRoute;
        }
    }
}
