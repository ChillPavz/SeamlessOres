//! Gives every ore the look of the stone it sits in. It runs last in each chunk, over what the game placed:
//! an ore stays where it is and stays the same ore, whichever feature, vein or data pack put it there.
use std::collections::{BTreeMap, HashMap};

use mod_api::{
    BlockKey, BlockState, BlockUpdateFlags, FeatureContext, FeatureError, FeatureType, HeightmapType, Registrar,
};

use crate::pairs::{ORES, PAIRS, STONES};

type Pos = [i32; 3];

/// What a block means to the ores beside it.
#[derive(Clone, Copy, Debug, PartialEq, Eq)]
enum Kind {
    Ore(usize),
    /// A stone we have ores for.
    Stone(usize),
    /// Air, water and what hangs on a wall: says nothing about the stone.
    Open,
    /// Any other block, the stones whose ores the game has included.
    Other,
}

const OPEN: [&str; 7] = [
    "minecraft:air",
    "minecraft:cave_air",
    "minecraft:water",
    "minecraft:lava",
    "minecraft:pointed_dripstone",
    "minecraft:glow_lichen",
    "minecraft:bubble_column",
];

/// How far a chunk's own ores and stones reach into the chunks beside it.
const SPILL: i32 = 8;
const SIDES: [Pos; 6] = [[0, -1, 0], [0, 1, 0], [0, 0, -1], [0, 0, 1], [-1, 0, 0], [1, 0, 0]];

fn beside(at: Pos) -> impl Iterator<Item = Pos> {
    SIDES.into_iter().map(move |side| [at[0] + side[0], at[1] + side[1], at[2] + side[2]])
}

pub struct Restyle {
    kinds: HashMap<BlockKey, Kind>,
    /// Our block for a stone and an ore.
    ours: HashMap<(usize, usize), BlockKey>,
}

impl Restyle {
    pub fn new(registrar: &mut dyn Registrar) -> Self {
        let mut kinds = HashMap::new();
        for id in OPEN {
            kinds.insert(registrar.block_key(id), Kind::Open);
        }
        for (stone, id) in STONES.iter().enumerate() {
            kinds.insert(registrar.block_key(id), Kind::Stone(stone));
        }
        for (ore, forms) in ORES.iter().enumerate() {
            for id in *forms {
                kinds.insert(registrar.block_key(id), Kind::Ore(ore));
            }
        }
        let mut ours = HashMap::new();
        for &(id, stone, ore) in PAIRS {
            let block = registrar.block_key(id);
            kinds.insert(block, Kind::Ore(ore));
            ours.insert((stone, ore), block);
        }
        Self { kinds, ours }
    }

    fn kind(&self, block: BlockKey) -> Kind {
        self.kinds.get(&block).copied().unwrap_or(Kind::Other)
    }
}

/// The stone that most sides of an ore touch, or `Other`. A tie leaves the ore as it is. None when no side
/// touches rock.
fn most(sides: impl Iterator<Item = Kind>) -> Option<Kind> {
    let mut counts: Vec<(Kind, u32)> = Vec::new();
    for kind in sides.filter(|kind| matches!(kind, Kind::Stone(_) | Kind::Other)) {
        match counts.iter_mut().find(|(known, _)| *known == kind) {
            Some((_, count)) => *count += 1,
            None => counts.push((kind, 1)),
        }
    }
    let top = counts.iter().map(|(_, count)| *count).max()?;
    let mut first = counts.iter().filter(|(_, count)| *count == top);
    match (first.next(), first.next()) {
        (Some((kind, _)), None) => Some(*kind),
        _ => Some(Kind::Other),
    }
}

/// The stone each ore sits in. An ore inside a vein takes the stone of the ores around it, from the
/// outside in.
fn stones(ores: &[Pos], mut kind_at: impl FnMut(Pos) -> Kind) -> BTreeMap<Pos, Kind> {
    let mut settled = BTreeMap::new();
    let mut inside = Vec::new();
    for &at in ores {
        match most(beside(at).map(&mut kind_at)) {
            Some(kind) => {
                settled.insert(at, kind);
            }
            None => inside.push(at),
        }
    }
    while !inside.is_empty() {
        let found: Vec<(Pos, Kind)> = inside
            .iter()
            .filter_map(|&at| Some((at, most(beside(at).filter_map(|near| settled.get(&near).copied()))?)))
            .collect();
        if found.is_empty() {
            break;
        }
        settled.extend(found);
        inside.retain(|at| !settled.contains_key(at));
    }
    settled
}

impl FeatureType for Restyle {
    fn place(&self, context: &mut dyn FeatureContext, [x, _, z]: Pos) -> Result<bool, FeatureError> {
        let Some(bottom) = context.min_y() else {
            return Ok(false);
        };
        let mut ores = Vec::new();
        let mut what = HashMap::new();
        // Most blocks are the same as the one below.
        let mut last: Option<(BlockState, Kind)> = None;
        for x in x - SPILL..x + 16 + SPILL {
            for z in z - SPILL..z + 16 + SPILL {
                let Some(top) = context.height(HeightmapType::OceanFloorWg, x, z) else {
                    return Ok(false);
                };
                for y in bottom..=top {
                    let Some(state) = context.block([x, y, z]) else {
                        return Ok(false);
                    };
                    let kind = match last {
                        Some((known, kind)) if known == state => kind,
                        _ => self.kind(state.block()),
                    };
                    last = Some((state, kind));
                    if let Kind::Ore(ore) = kind {
                        ores.push([x, y, z]);
                        what.insert([x, y, z], (ore, state.block()));
                    }
                }
            }
        }
        let stones = stones(&ores, |at| context.block(at).map_or(Kind::Other, |state| self.kind(state.block())));
        let mut changed = false;
        for (at, stone) in stones {
            let (Kind::Stone(stone), Some(&(ore, block))) = (stone, what.get(&at)) else {
                continue;
            };
            let Some(&ours) = self.ours.get(&(stone, ore)).filter(|ours| **ours != block) else {
                continue;
            };
            let state = context.state(ours);
            changed |= context.set_block(at, state, BlockUpdateFlags::CLIENTS);
        }
        Ok(changed)
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    const GRANITE: Kind = Kind::Stone(0);

    #[test]
    fn the_most_common_stone_wins_and_a_tie_changes_nothing() {
        let ore = Kind::Ore(0);
        assert_eq!(most([GRANITE, Kind::Other, GRANITE, ore].into_iter()), Some(GRANITE));
        assert_eq!(most([GRANITE, Kind::Open, Kind::Open].into_iter()), Some(GRANITE));
        assert_eq!(most([GRANITE, Kind::Other].into_iter()), Some(Kind::Other));
        assert_eq!(most([GRANITE, Kind::Stone(1)].into_iter()), Some(Kind::Other));
        assert_eq!(most([ore, Kind::Open].into_iter()), None);
    }

    #[test]
    fn an_ore_inside_a_vein_takes_the_stone_around_it() {
        let cube: Vec<Pos> = (0..125).map(|i| [i / 25, i / 5 % 5, i % 5]).collect();
        let found = stones(&cube, |at| if cube.contains(&at) { Kind::Ore(0) } else { GRANITE });
        assert_eq!(found.len(), 125);
        assert!(found.values().all(|kind| *kind == GRANITE));
    }

    #[test]
    fn an_ore_that_floats_is_left_alone() {
        assert!(stones(&[[0; 3], [1, 0, 0]], |_| Kind::Open).is_empty());
    }
}
