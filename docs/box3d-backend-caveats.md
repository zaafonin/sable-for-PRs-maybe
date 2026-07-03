# Box3D backend caveats and Rapier disparities

This document tracks known behavioral differences between Sable's original Rapier backend and the new Box3D backend.

The short version: Box3D is now usable for normal sublevels, terrain collision, common constraints, ropes, and Create: Simulated's physics staff, but it is not a byte-for-byte replacement for Rapier. Rapier is integrated through a Sable-specific virtual voxel collider and a generic 6-DOF joint API. Box3D is integrated through real baked shapes and typed joints.

## Backend selection

- `rapier`, `box3d`, and `static` are separate `PhysicsPipelineProvider` ids.
- `static` is Sable's no-simulation fallback backend. It is not Box3D.
- Selection order is: JVM property `sable.physics.backend`, environment variable `SABLE_PHYSICS_BACKEND`, then server config `physics_backend`.
- `physics_backend` is marked world-restart. Changing it after a `SubLevelPhysicsSystem` already exists does not swap the native backend in place. Restart the world/server or recreate the physics system.
- With `physics_backend = auto`, Rapier currently wins over Box3D because Rapier has the default provider priority and Box3D is explicitly lower priority.

## Terrain and voxel collision

Rapier:

- Uses Sable's custom `LevelCollider` and generates voxel contact manifolds lazily.
- Stores chunk voxel data in native maps and does not need to materialize every terrain block as an engine shape.
- Has Sable-specific interior/face/edge filtering in the contact dispatcher.

Box3D:

- Must create real Box3D hull shapes for global terrain and dynamic sublevels.
- Greedily merges full blocks by collider/material/callback identity and omits interior full blocks.
- Keeps static terrain section bodies at chunk-section origins and dynamic hulls local to the sublevel center of mass to avoid large float coordinates.

Caveats and workarounds:

- Very large or highly irregular structures may still upload slower than Rapier because Box3D needs actual shape creation.
- Callback-capable blocks are not greedily merged, so they can be slower and noisier than plain full blocks.
- Exact Rapier face/edge seam filtering is still missing. This can show up as small contact differences around adjacent voxel faces.
- If terrain or dynamic hull precision looks bad, first check that geometry is being baked in local coordinates, not absolute Minecraft coordinates.

## Contacts and block callbacks

Rapier:

- Runs Sable hooks during narrow-phase/solver contact generation.
- Can mutate solver contact properties such as tangent velocity and material response per contact.
- Reports contact force style data from the solver.

Box3D:

- Uses ordinary shape-vs-shape contacts.
- Uses pre-solve callbacks for block collision callbacks and can disable a contact for the current step.
- Reports collision effects using hit approach speed, not Rapier's exact contact force magnitude.
- Bakes friction/restitution onto Box3D shapes instead of overriding every solver contact.

Caveats and workarounds:

- Blocks that rely on tangent velocity or fake conveyor-like contact velocity are not exact yet.
- `removeCollision` is supported through pre-solve contact disabling.
- Impact thresholds may need gameplay retesting because Box3D's reported hit speed is not the same quantity as Rapier's contact force.

## Constraints and motors

Rapier:

- Exposes generic joints with six independent axes, per-axis locks, limits, mutable frames, and motors.
- Sable's bridge relies on Rapier's default acceleration-based motor model.
- Motor values mean `acceleration = stiffness * error + damping * velocity_error`.
- `hasMaxForce = false` leaves Rapier's motor force effectively unbounded.

Box3D:

- Has typed joints instead of a public generic 6-DOF joint.
- Maps supported Sable shapes as:
  - fixed/all axes locked -> `b3WeldJoint`
  - rotary/revolute -> `b3RevoluteJoint`
  - linear slider -> `b3PrismaticJoint`
  - spherical/all linear locked -> `b3SphericalJoint`
  - free/generic motor -> `b3MotorJoint`
- Converts Rapier motor gains to Box3D spring settings with `omega = sqrt(stiffness)` and `dampingRatio = damping / (2 * omega)`.
- Wakes dynamic attached bodies when constraint frames or motor targets are changed.

Caveats and workarounds:

- Generic lock masks that cannot be represented by one Box3D typed joint still return no handle.
- Box3D motor joints are designed as collision-responsive servos. They can feel slightly softer than Rapier's scalar generic motors even with equivalent acceleration gains.
- Box3D's internal substep count changes the discrete spring solve. Increasing `box3d_internal_substeps` improves stability but costs server time.
- Do not add hidden Box3D-only stiffness multipliers unless a gameplay feature explicitly wants a different feel from Rapier. The backend should preserve Rapier-style motor semantics.

## Creative Physics Staff

Create: Simulated drives the staff with a `FreeConstraint` from the static world to the sublevel and six unbounded motors:

- linear stiffness/damping: `2650 / 125`
- angular stiffness/damping: `10000 / 850`

Box3D uses `b3MotorJoint` for this. That is the intended Box3D primitive: it controls relative position/rotation while still allowing collision response.

Known difference:

- Rapier solves six scalar generic motor constraints with the configured solver iteration model.
- Box3D solves vector motor-joint springs with a soft joint model over Box3D internal substeps.
- The result can still feel a little more springy than Rapier, especially when moving heavy bodies fast or fighting contacts.

Recommended tuning:

- First use `box3d_internal_substeps = 6` as the baseline.
- If the staff or tall stacks feel too soft and tick time allows it, test `8`.
- If the server exceeds 50 mspt, lower back toward `6` or `4`.
- Raising the staff's own Simulated config damping/stiffness is a mod gameplay choice, not a backend parity fix.

## Ropes

Rapier:

- Ropes are point rigid bodies connected by Rapier rope joints plus damping joints.
- Rope points have mass `0.35`, cuboid collision, locked rotation, and universal drag.
- Adjacent segments are max-length constraints, not rest-length springs.

Box3D:

- Rope points are dynamic cuboid bodies with matching mass/friction and locked rotations.
- Adjacent segments use `b3DistanceJoint` with zero spring hertz and a `[linearSlop, length]` limit.
- Segment damping is applied as explicit relative-velocity force damping instead of a Box3D distance motor.

Caveats and workarounds:

- Box3D clamps zero distance to `B3_LINEAR_SLOP`, so zero-length endpoints are not mathematically identical to Rapier.
- Do not enable Box3D distance springs for rope segments; that turns slack ropes into rest-length rods.
- Do not use Box3D velocity motors as segment damping without retuning; Box3D motor limits are force caps, while Rapier's rope damping was acceleration-based.

## Kinematic contraptions

Rapier:

- Supports Sable's parent-body collider attachment path and solver hook behavior more directly.
- Can inject fake/tangent velocity through Sable contact hooks.

Box3D:

- Uploads kinematic contraption shapes and target velocities.
- Does not yet have exact fake/tangent contact velocity parity.

Caveats and workarounds:

- Contraption interactions involving conveyors, moving surfaces, or mounted colliders need focused gameplay tests.
- Treat kinematic contraptions as approximate until tangent velocity and parent-body attachment parity are implemented.

## Buoyancy and fluids

Rapier:

- Has native buoyancy/fluid drag/lift code in `rapier/src/buoyancy.rs`.

Box3D:

- Does not currently implement Sable's buoyancy path.

Caveats and workarounds:

- Water/fluid-heavy mechanics are not parity-complete on Box3D.
- This is a feature gap, not a tuning issue.

## Performance profile

Rapier:

- Faster at accepting raw voxel chunk uploads because it stores voxel data for a custom collider.
- Pays collision cost lazily when contact pairs are queried/generated.

Box3D:

- Pays more cost during upload because it creates real native shapes.
- Can be faster and more stable in small/medium active simulations once geometry is baked.
- Shape creation cost is sensitive to how much greedy merging succeeds.

Workarounds:

- Keep full-block merging enabled.
- Avoid callback colliders where not needed because callback blocks cannot be merged broadly.
- Batch dirty section rebuilds; avoid rebuilding a section for every neighbor update independently.
- Use local section/body coordinates for shape vertices.

## Debugging checklist

- Confirm the selected backend on the F3/debug line or logs before comparing behavior.
- For runtime tuning:
  - `/sable config box3d_internal_substeps 6`
  - `/sable config box3d_internal_substeps 8`
  - `/sable config contact_correction_speed 20`
  - `/sable config contact_correction_speed 40`
- Use `-Dsable.physics.box3d.debugStats=true` to log Box3D body/shape/contact counts.
- If a behavior is worse only on very large structures, check shape counts and upload time before tuning solver parameters.
- If a behavior differs only under Create: Simulated constraints, check whether the needed generic lock mask is one of the supported Box3D mappings.
