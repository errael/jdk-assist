## multi-sort-header-renderer

![multi-key-header-with-tooltip](images/multi-key-header-with-tooltip.png)

When sorting, the regular Java Swing JTable column header cell renderer only displays ascending/descending arrows for the primary key column; and the code is inaccessible and hidden away under `package sun.swing`. This project's artifact handles those problems.
- colored arrows and column header ToolTips are defined for up to 3 sort keys
- alternate icon sets: `dimmed` and `hollow` arrows, chosen per table
  (since 2.0.0)
- developers can define their own icons, icon sets and ToolTips
- developers can add additional icons, used if more that 3 sort keys are enabled
- the renderer can be extended, for example to customize the ToolTips, or to
  choose the icon set or the icon of each column
- ToolTips come from a resource bundle, so they can be translated

Version 2.0.0 needs Java 17; its module name is `com.raelity.jdk.multisortheader`.
Version 1.x, artifact id `table-sort-header-renderer`, runs on Java 8;
see [Migrating from 1.x](#migrating-from-1x).

A simple way to use this is:
```java
class MyTable extends JTable
{
    @Override
    protected JTableHeader createDefaultTableHeader() {
        return new JTableHeader(columnModel) {
            @Override
            protected TableCellRenderer createDefaultRenderer() {
                return new MultiSortHeaderRenderer();
            }
        };
    }
}
```
```xml
<dependency>
    <groupId>com.raelity.jdk</groupId>
    <artifactId>multi-sort-header-renderer</artifactId>
    <version>2.0.0</version>
</dependency>
```

#### Icon sets

Every icon is looked up in the `UIManager` with a key of the form
`MultiSortHeader.<order>Icon[-<n>][.<set>]`:
- `<order>` is `ascending`, `descending` or `natural`
- `-<n>` is the sort key index after the primary key, `1..(nKey-1)`;
  absent for the primary key
- `.<set>` is the icon set, `dimmed` or `hollow`; absent for the base set

For example `MultiSortHeader.ascendingIcon`, `MultiSortHeader.descendingIcon-1`,
`MultiSortHeader.ascendingIcon-2.dimmed`.
`MultiSortHeaderRenderer.getSortIconKey(sortOrder, sortKeyIndex, set)` returns the key.

A table chooses its icon set with
```java
MultiSortHeaderRenderer.setIconSet(table, MultiSortHeaderRenderer.DIMMED); // or HOLLOW
MultiSortHeaderRenderer.setIconSet(table, null);                           // base set
```
which keeps the set in the table's `MultiSortHeader.iconSet` client property and
repaints the header when the set changes. The renderer does not know why a set is
used; for example an application may show the dimmed set while it knows the rows
are out of order. If a set has no icon for a key, the base set's icon is used.
An application may define its own set by putting icons under keys with its own
set name.

![icon sets](images/icon-sets.png)

#### Defaults

When the class `MultiSortHeaderRenderer` is loaded, it defines defaults using
`UIManager.put()` _only if the key's value is null_, so developer defined values are
not overwritten, whether put before or after the class is loaded
(`MultiSortHeaderRenderer.installDefaults()` does the same).
- `MultiSortHeader.color`, `MultiSortHeader.color-1`, `MultiSortHeader.color-2`:
  the arrow colors of the first three keys. The primary color is a dark slate,
  `#2f4d61`, or a light slate, `#a9c1d6`, when `TableHeader.background` is dark;
  the others are green and orange.
- `MultiSortHeader.ascendingIcon[-n]`, `MultiSortHeader.descendingIcon[-n]`:
  filled arrows in those colors.
- `...Icon[-n].dimmed`: a `DimmedIcon` of the same key without `.dimmed`, looked up
  when painted, so a developer's base icon is dimmed too.
- `MultiSortHeader.dimmedAlpha`: the opacity of the dimmed set, a `Float`, `0.35`.
- `...Icon[-n].hollow`: outline arrows in those colors.
- `MultiSortHeader.naturalIcon[-n][.set]`: an empty icon.

All default icons are 17 x 7 pixels, so the header text does not move when the
set changes. The colors are read when an arrow is painted.

`DimmedIcon` (package `com.raelity.jdk.sun.swing.icon`) paints any icon, or a
`UIManager` icon by key, with reduced opacity; it can be used anywhere.

#### ToolTips

A sort key column's ToolTip is "primary sort key", "secondary sort key",
"tertiary sort key", then "sort key 4", "sort key 5", ... Each message is
looked up, in the table's locale, first with `UIManager.getString(key, locale)`,
then in the resource bundle `com.raelity.jdk.sun.swing.table.MultiSortHeaderRenderer`.

| Key | English |
|---|---|
| `MultiSortHeader.sortKeyToolTip` | primary sort key |
| `MultiSortHeader.sortKeyToolTip-1` | secondary sort key |
| `MultiSortHeader.sortKeyToolTip-2` | tertiary sort key |
| `MultiSortHeader.sortKeyToolTipN` | sort key {0} (a `MessageFormat`, {0} is the 1-based key number) |

#### Customizing

Override these in a subclass of `MultiSortHeaderRenderer`:
- `generateToolTip(JTable table, Integer sortKeyIndex, int column, SortOrder sortOrder, String iconSet)`
  to change or add to the ToolTip, for example to say why an icon set is shown.
  By default it calls the older `generateToolTip(Integer sortKeyIndex, Integer column, SortOrder sortOrder)`,
  so overrides of that one keep working.
- `getSortIconSet(JTable table, int column)` to choose the icon set per column;
  the default returns the table's set.
- `getSortIcon(JTable table, int column, SortOrder sortOrder, int sortKeyIndex)`
  to choose the icon of a sort key column; it is called only for columns that are
  sort keys.

For example
```java
class MyRenderer extends MultiSortHeaderRenderer
{
    @Override
    protected String generateToolTip(JTable table, Integer sortKeyIndex, int column,
                                     SortOrder sortOrder, String iconSet) {
        String tip = super.generateToolTip(table, sortKeyIndex, column, sortOrder, iconSet);
        return tip != null && DIMMED.equals(iconSet) ? tip + "; rows out of order" : tip;
    }
}
```

#### Migrating from 1.x

| 1.x | 2.0.0 |
|---|---|
| artifact `table-sort-header-renderer`, class `TableSortHeaderRenderer` | artifact `multi-sort-header-renderer`, class `MultiSortHeaderRenderer`, same package |
| runs on Java 8 | needs Java 17 |
| primary arrow is the L&F's `Table.ascendingSortIcon` / `Table.descendingSortIcon` | primary arrow is the renderer's own `MultiSortHeader.ascendingIcon` / `.descendingIcon`; to use the L&F's: `UIManager.put("MultiSortHeader.ascendingIcon", UIManager.getIcon("Table.ascendingSortIcon"))`, the same for descending |
| custom icons under `Table.ascendingSortIcon-1` etc. | rename to `MultiSortHeader.ascendingIcon-1` etc. |
| `Table.naturalSortIcon-n` copied from the L&F | one empty icon, `MultiSortHeader.naturalIcon` |
| the renderer is a `UIResource`, so Synth L&Fs (Nimbus, GTK) replace it | not a `UIResource`; kept under every L&F |
| "tertiary sort key" for every key after the second | "sort key 4", "sort key 5", ... |

The look changes: under Metal, the primary arrow is the renderer's drawn arrow
instead of Metal's image. The old artifact id has a 2.0.0 relocation pom that points
to the new one.

#### Notes

`MultiSortHeaderRenderer` is a modification of `sun.swing.table.DefaultTableCellHeaderRenderer`; other than supporting more than one sort key arrow display, if it does not behave the same then it is an issue/bug.

The boolean default `TableHeader.rightAlignSortArrow` is supported.

