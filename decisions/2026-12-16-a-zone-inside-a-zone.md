# A zone inside a zone

Date: 2026-12-16 (#2629)

Zones can nest: a table's pager is a `<nav>` inside the page's content
zone. Leaving the pager, the content zone counted as one rectangle, and that
rectangle surrounds the pager, so it lay in no direction at all: ↑ from
"Rows per page" went nowhere.

Leaving a zone, a zone around it is not one rectangle: its elements count
one by one, like elements outside any zone. ↑ from the pager reaches the
last row above it.
