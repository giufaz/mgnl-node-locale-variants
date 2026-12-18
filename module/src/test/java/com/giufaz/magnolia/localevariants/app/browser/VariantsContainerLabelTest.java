package com.giufaz.magnolia.localevariants.app.browser;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import info.magnolia.i18nsystem.SimpleTranslator;
import info.magnolia.module.site.SiteManager;
import info.magnolia.test.mock.jcr.MockNode;
import info.magnolia.ui.contentapp.column.jcr.JcrTitleColumnDefinition;
import info.magnolia.ui.contentapp.configuration.column.ComponentColumnDefinition;
import info.magnolia.ui.datasource.jcr.JcrDatasourceDefinition;
import info.magnolia.ui.filter.FilterContext;

import javax.jcr.Item;
import javax.jcr.Node;
import javax.jcr.RepositoryException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.giufaz.magnolia.localevariants.LocaleVariantStructure;
import com.vaadin.data.ValueProvider;

class VariantsContainerLabelTest {

    private final LocaleVariantStructure variantStructure = new LocaleVariantStructure(mock(SiteManager.class));
    private final SimpleTranslator i18n = mock(SimpleTranslator.class);

    private Node original;
    private Node container;
    private Node variant;

    // "summer-sale" with the variant de
    @BeforeEach
    void setUp() throws RepositoryException {
        original = new MockNode().addNode("summer-sale", "lvd:promo");
        container = original.addNode("localeVariants", "lv:localeVariants");
        variant = container.addNode("variant_de", "lvd:promo");
        variant.addMixin(LocaleVariantStructure.VARIANT_MIXIN);
        when(i18n.translate("node-locale-variants.container.label")).thenReturn("Localized <Variants>");
    }

    // --- Title columns: the cell is HTML, an icon then the name ---

    @SuppressWarnings("deprecation")
    @Test
    void test_inTitleColumn_onAContainer() {
        var cell = new VariantsContainerLabel.InTitleColumn(new JcrTitleColumnDefinition(), new JcrDatasourceDefinition(),
                variantStructure, i18n);

        String html = cell.apply(container);

        assertTrue(html.endsWith("Localized &lt;Variants&gt;"), "the label, escaped, after the icon: " + html);
        assertFalse(html.contains("localeVariants"), html);
    }

    @SuppressWarnings("deprecation")
    @Test
    void test_inTitleColumn_onOtherRows() {
        var cell = new VariantsContainerLabel.InTitleColumn(new JcrTitleColumnDefinition(), new JcrDatasourceDefinition(),
                variantStructure, i18n);

        assertTrue(cell.apply(original).endsWith("summer-sale"), cell.apply(original));
        assertTrue(cell.apply(variant).endsWith("variant_de"), cell.apply(variant));
    }

    // --- Component columns: the name is also what the column sorts by ---

    @Test
    void test_inComponentColumn_onAContainer() {
        var cell = new VariantsContainerLabel.InComponentColumn(componentColumn("name"), mock(FilterContext.class),
                variantStructure, i18n);

        assertEquals("Localized <Variants>", cell.getSortValue(container), "escaped later, when the cell is built");
    }

    @Test
    void test_inComponentColumn_onOtherRows() throws RepositoryException {
        original.setProperty("name", "Summer sale");
        var cell = new VariantsContainerLabel.InComponentColumn(componentColumn("name"), mock(FilterContext.class),
                variantStructure, i18n);

        assertEquals("Summer sale", cell.getSortValue(original), "the property the column shows");
        assertEquals("variant_de", cell.getSortValue(variant), "without it, the node name");
    }

    // --- Plain text columns: the value of a property ---

    @Test
    void test_inTextColumn() {
        ValueProvider<Item, Object> title = item -> item == original ? "Summer sale" : null;
        var cell = new VariantsContainerLabel.InTextColumn(title, variantStructure, i18n);

        assertEquals("Localized <Variants>", cell.apply(container), "shown as text: not escaped");
        assertEquals("Summer sale", cell.apply(original));
        assertNull(cell.apply(variant));
    }

    // --- A row that can't be read is shown as the app defines it ---

    @Test
    void test_onRepositoryError_asTheAppDefines() throws RepositoryException {
        Node broken = mock(Node.class);
        when(broken.isNodeType(anyString())).thenThrow(new RepositoryException("down"));
        when(broken.getPrimaryNodeType()).thenThrow(new RepositoryException("down"));
        ValueProvider<Item, Object> title = item -> "as the app defines";
        var cell = new VariantsContainerLabel.InTextColumn(title, variantStructure, i18n);

        assertEquals("as the app defines", cell.apply(broken));
    }

    private static ComponentColumnDefinition<Item> componentColumn(String name) {
        ComponentColumnDefinition<Item> definition = new ComponentColumnDefinition<>();
        definition.setName(name);
        return definition;
    }
}
