The natives in this folder are for Sable's experimental Box3D physics pipeline.

They link against Box3D from a local source checkout. Build them with:

    ./gradlew sable_box3d:buildBox3dNatives

By default the Gradle build looks for Box3D in ../box3d relative to the Sable checkout.
Override that with -Pbox3dSourceDir=/path/to/box3d or BOX3D_SOURCE_DIR.
