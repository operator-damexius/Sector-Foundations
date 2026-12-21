# PowerGen Energy Grid

PowerGen supplies power to Foundations industries on the same colony. Build
the Light Generator, then upgrade it through the vanilla industry menu to the
Medium and Heavy Generator.

| Tier | Base power |
|------|------------|
| Light Generator | 3 |
| Medium Generator | 6 |
| Heavy Generator | 10 |

Colony size, improvements, an Alpha Core, station status, and compatible special
items can add power. Demand scales with colony size and the LunaLib Energy
Demand Scale setting. A shortage reduces the powered portion of production in
proportion to supply divided by demand.

## Grid Control

On a player-owned colony, select a functional PowerGen industry and choose
**Manage PowerGen Grid**. Increase or decrease its boost level in the dialog.
Level 0 is the existing unboosted behavior. By default, each level adds:

- 2 power per functional PowerGen generator.
- 10% to powered base production, after accounting for grid shortages.
- 25% of base PowerGen upkeep.

The default maximum is level 3. Level, power, production, and upkeep values can
be adjusted in LunaLib under **Balance**. Lowering the maximum clamps the saved
level. The selected level is saved per colony and takes effect only while that
colony is player-owned and has a functional PowerGen; it resumes if the
PowerGen becomes functional again.

The boost affects the Recycler, Metalworks, Agrodome, Catalytic Reactor, Forge Works
(including its token output), and Subspace Node income. Commodity outputs are
rounded down to whole units, so a small percentage increase may not change the
displayed output immediately. Most core and improvement bonuses are applied
separately. Subspace income remains subject to its normal cap. Bastion defenses
do not depend on the grid and are not boosted.
