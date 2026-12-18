# Changelog

What changed in each version of the module, newest first. The files of every version are in [dist/](dist/).

## 0.3.0 (2026-12-18)

Three changes asked for by the first users of the module. Nothing changes in the content or in the configuration: to upgrade, replace the jar.

### The container of an item's variants is listed as "Localized Variants"

The node that holds the variants of an item was listed in the tree with its node name, `localeVariants`. Its row now reads "Localized Variants".

![The Promos app: under "summer-sale", the row "Localized Variants" holds its two variants](docs/images/changelog/0.3.0-localized-variants.png)

- Only the text of the row changes. The node keeps its name, so paths, Delivery API answers and exports are the same as before.
- It works where the first column of the browser is one of Magnolia's own: a component column (as in the apps generated from a content type, and in the Pages app), a title column, or a plain column that shows a property. With any other first column the row keeps the node name: see [Known limits and risks](docs/known-limits-and-risks.md).
- The text is the message `node-locale-variants.container.label` of the module.

### A variant's form says which variant it is

The form of a variant had the same title and the same tab as the form of its original. Now the title above the form ends with the variant's language, "Promo (locale variant: de)", and so does the tab, "summer-sale (de)". With an original and its variant open side by side, the two tabs can be told apart.

![The form of the German variant of "summer-sale": the title and the tab end with the language](docs/images/changelog/0.3.0-variant-form.png)

### The module's version is written out in its descriptor

The module descriptor took its version from the Maven build (`${project.version}`). In a project that builds the module from its sources, without the module's parent pom, the placeholder stayed as it was: Magnolia then showed `${project.version}` as the version of the module and treated it as a development version. The version is now written in the descriptor, so it is right however the module is built.

![The Configuration app: the node of the module with its version, 0.3.0](docs/images/changelog/0.3.0-module-version.png)

Projects that install the released jar were not affected: its descriptor always had the real version.

## 0.2.1 (2026-11-25)

- **Fixed: a new variant is in one language at every level of nesting.** In 0.2.0 the values inside nested fields (composite, multi-value and switchable fields) kept the other languages of the original in a new variant.

## 0.2.0 (2026-11-23)

First public version: language variants of content items and pages, edited, versioned and published on their own, and served by the Delivery API v2 in place of the original.
