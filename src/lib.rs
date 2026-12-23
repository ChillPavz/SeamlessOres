//! Seamless Ores for Horizon: ores that match the stone they form in. The blocks are data; this code
//! gives the ores of a new chunk the look of their stone.
mod pairs;
mod restyle;

use mod_api::{Hooks, Registrar, RegistrationContext};

#[derive(Default)]
struct SeamlessOres;

#[mod_api::horizon_mod]
impl Hooks for SeamlessOres {
    fn register(&self, registrar: &mut dyn Registrar, _: &RegistrationContext) {
        let restyle = restyle::Restyle::new(registrar);
        registrar.register_feature_type("restyle", Vec::new(), restyle);
    }
}
