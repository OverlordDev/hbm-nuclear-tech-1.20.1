# Blockstate property audit

`AssetGapGameTests.blockstateVariantsMatchRegisteredBlockProperties` walks every registered HBM block, reads its blockstate JSON and validates every variant key and every multipart condition against the block's `StateDefinition`:

- each named property must exist on the block;
- each value must be one the property accepts;
- multipart `OR` conditions are checked recursively, and property values given as arrays are all checked.

This catches blockstates left behind when a port block changed its state shape, for example the original `east/west/...` booleans after switching to `facing`. All checked blockstates pass at the current tree; the test now guards against regressions.
