import com.jme3.app.SimpleApplication;
import com.jme3.material.Material;
import com.jme3.math.ColorRGBA;
import com.jme3.math.Vector3f;
import com.jme3.renderer.queue.RenderQueue;
import com.jme3.scene.Geometry;
import com.jme3.scene.Spatial;
import com.jme3.scene.shape.Box;
import com.jme3.scene.shape.Sphere;
import com.jme3.light.AmbientLight;
import com.jme3.light.DirectionalLight;
import com.jme3.renderer.RenderManager;
import com.jme3.material.RenderState;

public class PigFirstPersonDemo extends SimpleApplication {

    public static void main(String[] args) {
        new PigFirstPersonDemo().start();
    }

    @Override
    public void simpleInitApp() {
        flyCam.setMoveSpeed(8f);
        flyCam.setDragToRotate(false);
        inputManager.setCursorVisible(false);

        cam.setLocation(new Vector3f(0, 2, 8));
        cam.lookAt(new Vector3f(0, 1, 0), Vector3f.UNIT_Y);

        rootNode.addLight(new AmbientLight(new ColorRGBA(0.65f, 0.65f, 0.65f, 1)));
        DirectionalLight sun = new DirectionalLight();
        sun.setDirection(new Vector3f(-0.4f, -1f, -0.5f).normalizeLocal());
        sun.setColor(ColorRGBA.White);
        rootNode.addLight(sun);

        addSky();
        addPig();
        box("Ground", new Vector3f(100, 0.1f, 100),
            new Vector3f(0, -0.1f, 0), lit(new ColorRGBA(0.25f, 0.48f, 0.2f, 1)));
    }

    private void addPig() {
        Material pink = lit(new ColorRGBA(0.95f, 0.48f, 0.55f, 1));
        Material darkPink = lit(new ColorRGBA(0.72f, 0.22f, 0.3f, 1));
        Material black = lit(new ColorRGBA(0.08f, 0.04f, 0.05f, 1));

        box("Body", new Vector3f(0.65f, 0.48f, 0.85f),
            new Vector3f(0, 0.75f, 0), pink);
        box("Head", new Vector3f(0.48f, 0.45f, 0.42f),
            new Vector3f(0, 1.18f, 0.85f), pink);
        box("Snout", new Vector3f(0.32f, 0.2f, 0.18f),
            new Vector3f(0, 1.05f, 1.42f), darkPink);

        box("Left ear", new Vector3f(0.14f, 0.25f, 0.1f),
            new Vector3f(-0.32f, 1.78f, 0.83f), darkPink);
        box("Right ear", new Vector3f(0.14f, 0.25f, 0.1f),
            new Vector3f(0.32f, 1.78f, 0.83f), darkPink);

        sphere("Left eye", 0.07f, new Vector3f(-0.3f, 1.32f, 1.2f), black);
        sphere("Right eye", 0.07f, new Vector3f(0.3f, 1.32f, 1.2f), black);
        sphere("Left nostril", 0.045f, new Vector3f(-0.13f, 1.08f, 1.59f), black);
        sphere("Right nostril", 0.045f, new Vector3f(0.13f, 1.08f, 1.59f), black);

        for (float x : new float[] {-0.42f, 0.42f}) {
            for (float z : new float[] {-0.55f, 0.55f}) {
                box("Leg", new Vector3f(0.16f, 0.24f, 0.16f),
                    new Vector3f(x, 0.24f, z), darkPink);
            }
        }
    }

    private void addSky() {
        Material skyMaterial = new Material(assetManager, "Common/MatDefs/Misc/Unshaded.j3md");
        skyMaterial.setColor("Color", new ColorRGBA(0.42f, 0.72f, 0.98f, 1));
        skyMaterial.getAdditionalRenderState().setFaceCullMode(RenderState.FaceCullMode.Off);

        Geometry sky = new Geometry("Sky", new Sphere(16, 32, 300));
        sky.setMaterial(skyMaterial);
        sky.setQueueBucket(RenderQueue.Bucket.Sky);
        sky.setCullHint(Spatial.CullHint.Never);
        rootNode.attachChild(sky);
    }

    private void box(String name, Vector3f halfExtents, Vector3f position, Material material) {
        Geometry geometry = new Geometry(name, new Box(
            halfExtents.x, halfExtents.y, halfExtents.z));
        geometry.setMaterial(material);
        geometry.setLocalTranslation(position);
        rootNode.attachChild(geometry);
    }

    private void sphere(String name, float radius, Vector3f position, Material material) {
        Geometry geometry = new Geometry(name, new Sphere(12, 12, radius));
        geometry.setMaterial(material);
        geometry.setLocalTranslation(position);
        rootNode.attachChild(geometry);
    }

    private Material lit(ColorRGBA color) {
        Material material = new Material(assetManager, "Common/MatDefs/Light/Lighting.j3md");
        material.setBoolean("UseMaterialColors", true);
        material.setColor("Diffuse", color);
        material.setColor("Ambient", color.mult(0.7f));
        return material;
    }
}
