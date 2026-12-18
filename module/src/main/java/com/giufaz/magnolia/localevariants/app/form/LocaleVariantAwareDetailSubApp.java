package com.giufaz.magnolia.localevariants.app.form;

import info.magnolia.config.MutableWrapper;
import info.magnolia.context.MgnlContext;
import info.magnolia.i18nsystem.SimpleTranslator;
import info.magnolia.objectfactory.ComponentProvider;
import info.magnolia.ui.api.app.AppDescriptor;
import info.magnolia.ui.api.app.SubApp;
import info.magnolia.ui.api.app.SubAppContext;
import info.magnolia.ui.api.app.SubAppDescriptor;
import info.magnolia.ui.api.location.Location;
import info.magnolia.ui.api.view.View;
import info.magnolia.ui.contentapp.detail.ContentDetailSubApp;
import info.magnolia.ui.datasource.WithDatasource;
import info.magnolia.ui.datasource.jcr.JcrDatasourceDefinition;

import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

import javax.jcr.Node;
import javax.jcr.RepositoryException;
import javax.jcr.Session;

import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.giufaz.magnolia.localevariants.LocaleVariantStructure;

import jakarta.inject.Inject;

/**
 * Decorates a detail sub-app of an enabled app: set as its
 * {@code subAppClass}, it creates the sub-app's original class (Magnolia's or
 * a project's) and delegates everything to it.
 *
 * <p>
 * On a locale variant the original class gets the twin definition
 * {@code <subApp>_lvTwin}, built by the app definition transformer: the same
 * form with the node name read-only and no i18n field. On any other item: the
 * sub-app's original definition.
 *
 * <p>
 * A variant's form says which variant it is: its locale follows the title
 * above the form ("Promos (locale variant: de_CH)") and the text of the tab
 * ("summer-sale (de_CH)"), which are otherwise the same as the original's.
 */
public class LocaleVariantAwareDetailSubApp implements SubApp {

    public static final String TWIN_SUFFIX = "_lvTwin";

    private static final Logger log = LoggerFactory.getLogger(LocaleVariantAwareDetailSubApp.class);
    // React (Warp) detail forms are installed
    private static final boolean WARP_FORMS_INSTALLED = isClassPresent("info.magnolia.warp.engine.form.SelectedLocale");

    private final SubApp variantCompatibleDetailsApp;
    private final ComponentProvider componentProvider;
    private final SimpleTranslator i18n;
    // The locale of the variant the sub-app is opened on: null on any other item
    private final Locale variantLocale;
    private final boolean isVariant;

    @Inject
    public LocaleVariantAwareDetailSubApp(SubAppContext subAppContext, ComponentProvider componentProvider,
            LocaleVariantStructure variantStructure, SimpleTranslator i18n) {
        this.componentProvider = componentProvider;
        this.i18n = i18n;
        AppDescriptor appDef = subAppContext.getAppContext().getAppDescriptor();
        SubAppDescriptor origDetailAppDef = subAppContext.getSubAppDescriptor();
        SubAppDescriptor twinDetailAppDef = appDef.getSubApps().get(origDetailAppDef.getName() + TWIN_SUFFIX);

        String workspace = workspaceOf(origDetailAppDef, appDef);
        Location loc = subAppContext.getLocation();

        this.variantLocale = twinDetailAppDef == null ? null : variantLocaleAt(loc, workspace, variantStructure);
        this.isVariant = variantLocale != null;
        this.variantCompatibleDetailsApp = createVariantCompatibleDetailsApp(
                appDef,
                origDetailAppDef,
                twinDetailAppDef);
    }

    private SubApp createVariantCompatibleDetailsApp(
            AppDescriptor appDef,
            SubAppDescriptor origDetailAppDef,
            SubAppDescriptor twinDetailAppDef) {

        // The original DetailsApp class is kept in the twin
        // If the twin is not found, use a standard ContentDetailSubApp
        if (twinDetailAppDef == null) {
            var warnMsg = "[node-locale-variants] No twin for {}:{}: opened as {}";
            log.warn(warnMsg, appDef.getName(), origDetailAppDef.getName(), ContentDetailSubApp.class.getName());
            return componentProvider.newInstance(ContentDetailSubApp.class);
        }

        Class<? extends SubApp> origDetailsAppClass = twinDetailAppDef.getSubAppClass();
        // A definition passed as parameter wins over the one of the sub-app context
        if (isVariant) {
            var twinOfThisVariant = withVariantLocaleInLabel(twinDetailAppDef);
            var variantSpecificDetailsApp = componentProvider.newInstance(origDetailsAppClass, twinOfThisVariant);
            return variantSpecificDetailsApp;
        } else {
            var originalDetailsApp = componentProvider.newInstance(origDetailsAppClass);
            return originalDetailsApp;
        }
    }

    // The twin definition with the variant's locale in its label, which Magnolia
    // shows as the title above the form: a copy for this sub-app, the registered
    // definition is not changed. If the copy can't be made: the twin as it is
    private SubAppDescriptor withVariantLocaleInLabel(SubAppDescriptor twinDetailAppDef) {
        try {
            String label = twinDetailAppDef.getLabel();
            String labelWithLocale = StringUtils.isBlank(label)
                    ? i18n.translate("node-locale-variants.detail.titleWithoutLabel", variantLocale)
                    : i18n.translate("node-locale-variants.detail.title", label, variantLocale);
            SubAppDescriptor twinOfThisVariant = MutableWrapper.wrap(twinDetailAppDef);
            MutableWrapper.asMutable(twinOfThisVariant).setProperty("label", labelWithLocale);
            return twinOfThisVariant;
        } catch (RuntimeException e) {
            var warnMsg = "[node-locale-variants] Can't put the locale {} in the title of {}: title left as it is";
            log.warn(warnMsg, variantLocale, twinDetailAppDef.getName(), e);
            return twinDetailAppDef;
        }
    }

    // A variant's React form must open in the default locale, whatever the editor
    // picked in other forms of the app
    @Override
    public View start(Location location) {
        if (isVariant && WARP_FORMS_INSTALLED) {
            Supplier<View> appViewOpener = () -> variantCompatibleDetailsApp.start(location);
            return WarpFormLocale.withDefaultLocale(componentProvider, appViewOpener);
        } else {
            return variantCompatibleDetailsApp.start(location);
        }
    }

    // The text of the tab. Where it is the item's name, a variant has the same
    // one as its original: its locale tells the two tabs apart
    @Override
    public String getCaption() {
        String caption = variantCompatibleDetailsApp.getCaption();
        return isVariant ? StringUtils.defaultString(caption) + " (" + variantLocale + ")" : caption;
    }

    // --- Everything else goes to the delegated variant compatible details app ---

    @Override
    public void stop() {
        variantCompatibleDetailsApp.stop();
    }

    @Override
    public void locationChanged(Location location) {
        variantCompatibleDetailsApp.locationChanged(location);
    }

    @Override
    public String getSubAppId() {
        return variantCompatibleDetailsApp.getSubAppId();
    }

    @Override
    public boolean supportsLocation(Location location) {
        return variantCompatibleDetailsApp.supportsLocation(location);
    }

    @Override
    public View getView() {
        return variantCompatibleDetailsApp.getView();
    }

    @Override
    public boolean isCloseable() {
        return variantCompatibleDetailsApp.isCloseable();
    }

    @Override
    public String getIcon(Location location) {
        return variantCompatibleDetailsApp.getIcon(location);
    }

    // --- Helpers ---

    // The locale of the variant at the location, null if the location is not a
    // variant's
    private static Locale variantLocaleAt(
            Location location,
            String workspace,
            LocaleVariantStructure variantStructure) {

        var detailsAppLocation = ContentDetailSubApp.DetailLocation.wrap(location);
        String nodePath = detailsAppLocation.getNodePath();
        boolean isNewNode = ContentDetailSubApp.VIEW_TYPE_ADD.equals(detailsAppLocation.getViewType());

        if (workspace == null || nodePath == null || isNewNode) {
            return null;
        }
        try {
            Session session = MgnlContext.getJCRSession(workspace);
            if (!session.nodeExists(nodePath)) {
                return null;
            }
            Node node = session.getNode(nodePath);
            return variantStructure.isValidVariant(node) ? variantStructure.getVariantLocale(node) : null;
        } catch (RepositoryException | RuntimeException e) {
            var warnMsg = "[node-locale-variants] Can't read {}:{}: form left as the app defines it";
            log.warn(warnMsg, workspace, nodePath, e);
            return null;
        }
    }

    // The sub-app's own datasource, else the app's
    private static String workspaceOf(SubAppDescriptor origDetailAppDef, AppDescriptor appDef) {
        for (Object def : List.of(origDetailAppDef, appDef)) {
            if (def instanceof WithDatasource<?> withDatasource
                    && withDatasource.getDatasource() instanceof JcrDatasourceDefinition jcrDatasource) {
                return jcrDatasource.getWorkspace();
            }
        }
        return null;
    }

    private static boolean isClassPresent(String className) {
        try {
            Class.forName(className, false, LocaleVariantAwareDetailSubApp.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }
}
