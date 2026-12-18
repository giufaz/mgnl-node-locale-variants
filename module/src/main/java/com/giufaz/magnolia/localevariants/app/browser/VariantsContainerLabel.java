package com.giufaz.magnolia.localevariants.app.browser;

import info.magnolia.i18nsystem.SimpleTranslator;
import info.magnolia.ui.contentapp.column.jcr.JcrTitleColumnDefinition;
import info.magnolia.ui.contentapp.column.jcr.JcrTitleComponentValueProvider;
import info.magnolia.ui.contentapp.configuration.column.ComponentColumnDefinition;
import info.magnolia.ui.contentapp.configuration.column.TitleColumnDefinition;
import info.magnolia.ui.datasource.jcr.JcrDatasourceDefinition;
import info.magnolia.ui.filter.FilterContext;

import javax.jcr.Item;
import javax.jcr.Node;
import javax.jcr.RepositoryException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.giufaz.magnolia.localevariants.LocaleVariantStructure;
import com.vaadin.data.ValueProvider;

import jakarta.inject.Inject;

/**
 * The name editors read on the row of a variants container: "Localized
 * Variants" (message {@value #MESSAGE_KEY}) in place of the node name
 * {@code localeVariants}. Only what the browser shows changes: the node keeps
 * its name.
 *
 * <p>
 * The app definition transformer sets one of these value providers on the
 * first column of every view, by the kind of the column. Each one is the
 * column's own provider with one difference, the text on container rows:
 * icons, paths, sorting and every other row stay as the app defines them.
 */
public final class VariantsContainerLabel {

    public static final String MESSAGE_KEY = "node-locale-variants.container.label";

    private static final Logger log = LoggerFactory.getLogger(VariantsContainerLabel.class);

    private VariantsContainerLabel() {
    }

    /** For {@code jcrTitleColumn} and {@code titleColumn}. */
    // The provider Magnolia uses for both column types is declared in the
    // deprecated JcrTitleColumnDefinition
    @SuppressWarnings("deprecation")
    public static class InTitleColumn extends JcrTitleColumnDefinition.JcrTitleValueProvider {

        private final LocaleVariantStructure variantStructure;
        private final SimpleTranslator i18n;

        @Inject
        public InTitleColumn(TitleColumnDefinition<Item> definition, JcrDatasourceDefinition datasource,
                LocaleVariantStructure variantStructure, SimpleTranslator i18n) {
            super(definition, datasource);
            this.variantStructure = variantStructure;
            this.i18n = i18n;
        }

        // Shown as HTML: escaped
        @Override
        protected String getTitle(Item item) {
            return isContainer(item, variantStructure) ? escapeHtml(i18n.translate(MESSAGE_KEY)) : super.getTitle(item);
        }
    }

    /** For {@code componentColumn} and {@code jcrComponentColumn}. */
    public static class InComponentColumn extends JcrTitleComponentValueProvider {

        private final LocaleVariantStructure variantStructure;
        private final SimpleTranslator i18n;

        @Inject
        public InComponentColumn(ComponentColumnDefinition<Item> definition, FilterContext filterContext,
                LocaleVariantStructure variantStructure, SimpleTranslator i18n) {
            super(definition, filterContext);
            this.variantStructure = variantStructure;
            this.i18n = i18n;
        }

        // Escaped by the provider when it builds the cell
        @Override
        protected String getName(Item item) {
            return isContainer(item, variantStructure) ? i18n.translate(MESSAGE_KEY) : super.getName(item);
        }
    }

    /**
     * For a column with no type, which shows the value of a property as text:
     * a container has none of the app's properties, its cell would be empty.
     */
    public static class InTextColumn implements ValueProvider<Item, Object> {

        private final ValueProvider<Item, ?> propertyValue;
        private final LocaleVariantStructure variantStructure;
        private final SimpleTranslator i18n;

        // propertyValue: what the column shows without this provider, passed by
        // the grid
        @Inject
        public InTextColumn(ValueProvider<Item, ?> propertyValue, LocaleVariantStructure variantStructure,
                SimpleTranslator i18n) {
            this.propertyValue = propertyValue;
            this.variantStructure = variantStructure;
            this.i18n = i18n;
        }

        // Shown as text: no escaping
        @Override
        public Object apply(Item item) {
            return isContainer(item, variantStructure) ? i18n.translate(MESSAGE_KEY) : propertyValue.apply(item);
        }
    }

    // A row that can't be read is shown as the app defines it
    private static boolean isContainer(Item item, LocaleVariantStructure variantStructure) {
        try {
            return item instanceof Node node && variantStructure.isVariantsContainer(node);
        } catch (RepositoryException e) {
            log.warn("[node-locale-variants] Can't read {}: its row keeps the name the app shows", item, e);
            return false;
        }
    }
}
