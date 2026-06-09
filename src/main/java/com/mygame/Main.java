package com.mygame;

import com.jme3.app.SimpleApplication;
import com.jme3.bullet.BulletAppState;
import com.jme3.bullet.collision.shapes.CollisionShape;
import com.jme3.bullet.control.BetterCharacterControl;
import com.jme3.bullet.objects.PhysicsRigidBody;
import com.jme3.bullet.util.CollisionShapeFactory;
import com.jme3.input.KeyInput;
import com.jme3.input.MouseInput;
import com.jme3.input.controls.ActionListener;
import com.jme3.input.controls.AnalogListener;
import com.jme3.input.controls.KeyTrigger;
import com.jme3.input.controls.MouseAxisTrigger;
import com.jme3.light.DirectionalLight;
import com.jme3.math.ColorRGBA;
import com.jme3.math.FastMath;
import com.jme3.math.Quaternion;
import com.jme3.math.Vector3f;
import com.jme3.renderer.RenderManager;
import com.jme3.scene.CameraNode;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.scene.control.CameraControl;
import com.jme3.system.AppSettings;

/**
 * This is the Main Class of your Game. You should only do initialization here.
 * Move your Logic into AppStates or Controls
 * @author normenhansen
 */
public class Main extends SimpleApplication  implements ActionListener, AnalogListener{
    
    private BetterCharacterControl bcc;
    private Node playerNode;
    
    // Rotate with mouse
    private float yaw = 0;   // Accumulated left-right turn
    private float pitch = 0; // Accumulated up-dn turn
    private float mouseSensitivity = 2.0f; // Mouse sensitivity
    //private final Quaternion yawMousRotation = new Quaternion();
    //private final Quaternion pitchMousRotation = new Quaternion();

    // Direction of movement
    private boolean isMoveForward = false, isMoveBackward = false, isMoveLeft = false, isMoveRight = false, 
            isJump = false;
    private final Vector3f walkDirection = new Vector3f();
    private final Vector3f lastWalkDirection = new Vector3f(); // Past direction of movement
    private final float RUN_SPEED = 10f;
    
    private boolean isDontRotate = false, bDoItOnes = true;
    private float tiket = 0f;
    
    // Player statemachine
    //protected enum State { IDLE, RUN, JUMP, FALL}
    
    // TMP Variables for intermediate calculations
    private final Vector3f tmpCamDir = new Vector3f(); 
    private final Vector3f tmpCamLeft = new Vector3f();
    private final Vector3f VectZero = Vector3f.ZERO;
    
    public static void main(String[] args) {
        Main app = new Main();
        AppSettings settings = new AppSettings(true);
        settings.setFrameRate(120); 
        settings.setResolution(1280, 720); 
        settings.setVSync(false); 
        //app.setShowSettings(false);
        app.setSettings(settings);
        app.start();
    }

    @Override
    public void simpleInitApp() {
        // ----
        DirectionalLight sun = new DirectionalLight();
        sun.setDirection(new Vector3f(1.0f, -1.0f, 1.0f).normalizeLocal());
        sun.setColor(ColorRGBA.White);
        rootNode.addLight(sun);
        
        // ----
        BulletAppState bulletAppState = new BulletAppState();
        bulletAppState.setThreadingType(BulletAppState.ThreadingType.PARALLEL);
        stateManager.attach(bulletAppState);
        bulletAppState.getPhysicsSpace().setAccuracy(1f / 60f);
        bulletAppState.getPhysicsSpace().setMaxSubSteps(4);
        bulletAppState.setDebugEnabled(true);
        
        // ----
        Spatial scene = assetManager.loadModel("Scenes/Scene.j3o");
        rootNode.attachChild(scene);
        CollisionShape sceneShape = CollisionShapeFactory.createMeshShape(scene);
        PhysicsRigidBody scenePhys = new PhysicsRigidBody(sceneShape, 0.0f);
        bulletAppState.getPhysicsSpace().addCollisionObject(scenePhys);
        
        // ----
        playerNode = (Node)assetManager.loadModel("Models/Player.j3o");
        rootNode.attachChild(playerNode);
        bcc = new BetterCharacterControl(0.6f, 1.8f, 80f);
        playerNode.addControl(bcc);
        bulletAppState.getPhysicsSpace().add(bcc);
        //bcc.getRigidBody().setActivate(true);
        
        // ----
        enqueue(() -> {
            //flyCam.setEnabled(false);
            inputManager.setCursorVisible(false);
        });
        
        
        CameraNode camNode = new CameraNode("MainCameraNode", cam);
        camNode.setControlDir(CameraControl.ControlDirection.SpatialToCamera);
        playerNode.attachChild(camNode);
        camNode.setLocalTranslation(-2.0f, 1f, -4.0f);
        camNode.rotate(0f, 15 * FastMath.DEG_TO_RAD, 0f);

        setupInput();
    }
    
    private void setupInput() {
        inputManager.addMapping("MoveLeft", new KeyTrigger(KeyInput.KEY_A));
        inputManager.addMapping("MoveRight", new KeyTrigger(KeyInput.KEY_D));
        inputManager.addMapping("MoveForward", new KeyTrigger(KeyInput.KEY_W));
        inputManager.addMapping("MoveBack", new KeyTrigger(KeyInput.KEY_S));
        inputManager.addMapping("Jump", new KeyTrigger(KeyInput.KEY_SPACE));

        inputManager.addMapping("LookLeft", new MouseAxisTrigger(MouseInput.AXIS_X, true));
        inputManager.addMapping("LookRight", new MouseAxisTrigger(MouseInput.AXIS_X, false));
        inputManager.addMapping("LookUp", new MouseAxisTrigger(MouseInput.AXIS_Y, false));
        inputManager.addMapping("LookDown", new MouseAxisTrigger(MouseInput.AXIS_Y, true));

        inputManager.addListener(this, "MoveLeft", "MoveRight", "MoveForward", "MoveBack", "Jump");
        inputManager.addListener(this, "LookLeft", "LookRight", "LookUp", "LookDown");
    }

    @Override
    public void onAnalog(String name, float value, float tpf) {
        if(isDontRotate) return;
    
        float delta = value * mouseSensitivity;
        float curYaw = 0f, curPitch = 0f; 
        if (name.equals("LookLeft"))  curYaw += delta;
        if (name.equals("LookRight")) curYaw -= delta;
        if (name.equals("LookUp"))    curPitch -= delta;
        if (name.equals("LookDown"))  curPitch += delta;
        
        if(Math.abs(curYaw)>0.001f || Math.abs(curPitch)>0.001f){
            yaw += curYaw;
            while (yaw > FastMath.TWO_PI) yaw -= FastMath.TWO_PI;
            while (yaw < -FastMath.TWO_PI) yaw += FastMath.TWO_PI;
            //pitch += curPitch;
            //pitch = FastMath.clamp(pitch, -FastMath.HALF_PI, FastMath.HALF_PI);
            //yawMousRotation.fromAngles(0, yaw, 0f);
            //pitchMousRotation.fromAngles(pitch, 0f, 0f);
            //tiket++;
            //System.out.println(tiket+" yaw= "+curYaw + " pitch= " + curPitch);
        }
    }
    
    @Override
    public void onAction(String name, boolean isPressed, float tpf) {
        if (name.equals("MoveForward")) isMoveForward = isPressed;
        if (name.equals("MoveBack"))    isMoveBackward = isPressed;
        if (name.equals("MoveLeft"))    isMoveLeft = isPressed;
        if (name.equals("MoveRight"))   isMoveRight = isPressed; 
        if (name.equals("Jump"))   isJump = isPressed; 
    } 
    
    @Override
    public void simpleUpdate(float tpf) {
        updateRotation(tpf);
        updateMovement(tpf);
        
        // We show the triggering isOnGround()
        if(bDoItOnes && bcc.isOnGround() == false){
            bDoItOnes = false;
            tiket++;
            System.out.println(tiket + " Fall");
        }
        else bDoItOnes = true;
    }

    // Moving the physical body
    private void updateMovement(float tpf) {
     
        tmpCamDir.set(cam.getDirection()).setY(0).normalizeLocal();
        tmpCamLeft.set(cam.getLeft()).setY(0).normalizeLocal();
        
        walkDirection.set(0, 0, 0);
        if (isMoveLeft)  walkDirection.addLocal(tmpCamLeft);
        if (isMoveRight) walkDirection.addLocal(tmpCamLeft.negateLocal());
        if (isMoveForward) walkDirection.addLocal(tmpCamDir);
        if (isMoveBackward) walkDirection.addLocal(tmpCamDir.negateLocal());
 
        // Checks - if and lastWalkDirection added for optimization, they can be commented out.
        /*if(!walkDirection.isSimilar(VectZero, 0.0001f))*/
            walkDirection.normalizeLocal().multLocal(RUN_SPEED).setY(0);
       // if(!walkDirection.isSimilar(lastWalkDirection, 0.0001f)){
            bcc.setWalkDirection(walkDirection);
            //lastWalkDirection.set(walkDirection);
            //playerPhysicsControl.getRigidBody().activate();
            //tiket++;
            //System.out.println(tiket);
       // }             
    }
    
    // Rotate the physical body
    private void updateRotation(float tpf){
        Vector3f viewDirection = new Vector3f();
        viewDirection.x = FastMath.sin(yaw);
        viewDirection.z = FastMath.cos(yaw);
        viewDirection.y = 0; 
        viewDirection.normalizeLocal(); 
        bcc.setViewDirection(viewDirection);
    }
    
    @Override
    public void simpleRender(RenderManager rm) {
        //TODO: add render code
    }
}

