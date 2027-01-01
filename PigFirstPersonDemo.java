import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/**
 * A tiny 3D pig-possession adventure made entirely with the Java standard library.
 * Run with: javac PigFirstPersonDemo.java && java PigFirstPersonDemo
 */
public final class PigFirstPersonDemo {
    private PigFirstPersonDemo() { }

    public static void main(String[] args) {
        if (args.length > 0 && "--self-test".equals(args[0])) {
            runSelfTest();
            return;
        }
        SwingUtilities.invokeLater(new Runnable() {
            @Override public void run() {
                JFrame frame = new JFrame("PIG//PILOT — The Possession Project");
                GamePanel game = new GamePanel();
                frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
                frame.setContentPane(game);
                frame.pack();
                frame.setLocationRelativeTo(null);
                frame.setVisible(true);
                game.requestFocusInWindow();
            }
        });
    }

    private static void runSelfTest() {
        GameRules rules = new GameRules();
        if (rules.upgradeCost() != 30 || rules.flightThrust() <= 9.8
                || rules.heatLimit <= 0 || rules.spaceHeight <= 0) {
            throw new AssertionError("Game progression rules are invalid");
        }
        double baseThrust = rules.flightThrust();
        rules.money = 30;
        rules.buyUpgrade();
        if (rules.upgradeLevel != 1 || rules.upgradeCost() != 65) {
            throw new AssertionError("Upgrade progression is invalid");
        }
        if (rules.flightThrust() <= baseThrust || rules.buyUpgrade()) {
            throw new AssertionError("Upgrade effects or affordability are invalid");
        }
        rules.heat = 99;
        if (!rules.updateHeat(0.1, true) || !rules.overheated) {
            throw new AssertionError("Flight rig did not overheat at its limit");
        }
        if (!rules.updateHeat(3.0, false) || rules.overheated) {
            throw new AssertionError("Flight rig did not reset after cooling");
        }
        if (rules.reachSpace(rules.spaceHeight - 1) || !rules.reachSpace(rules.spaceHeight)
                || rules.reachSpace(rules.spaceHeight + 1)) {
            throw new AssertionError("Space victory progression is invalid");
        }
        System.out.println("Game rules self-test passed");
    }

    private static final class GameRules {
        int upgradeLevel;
        int money;
        double heat;
        boolean overheated;
        boolean won;
        final double heatLimit = 100.0;
        final double spaceHeight = 180.0;

        int upgradeCost() {
            return 30 + upgradeLevel * 35;
        }

        double flightThrust() {
            return 15.0 + upgradeLevel * 3.5;
        }

        boolean buyUpgrade() {
            if (upgradeLevel >= 4 || money < upgradeCost()) return false;
            money -= upgradeCost();
            upgradeLevel++;
            return true;
        }

        boolean updateHeat(double seconds, boolean thrusting) {
            boolean wasOverheated = overheated;
            if (thrusting && !overheated) {
                heat = Math.min(heatLimit, heat + (24.0 - upgradeLevel * 3.0) * seconds);
                if (heat >= heatLimit) overheated = true;
            } else {
                heat = Math.max(0.0, heat - 22.0 * seconds);
                if (overheated && heat < 42.0) overheated = false;
            }
            return wasOverheated != overheated;
        }

        boolean reachSpace(double altitude) {
            if (won || altitude < spaceHeight) return false;
            won = true;
            return true;
        }

    }

    private static final class GamePanel extends JPanel {
        private static final long serialVersionUID = 1L;
        private static final double PI = Math.PI;
        private static final Color GOLD = new Color(255, 204, 57);
        private final transient Set<Integer> down = new HashSet<Integer>();
        private final transient GameRules rules = new GameRules();
        private final transient List<Coin> coins = new ArrayList<Coin>();
        private final Timer timer;
        private long lastFrame = System.nanoTime();
        private double x;
        private double y;
        private double z;
        private double verticalSpeed;
        private double yaw;
        private double pitch = -0.07;
        private double fov = 76.0;
        private boolean pig = true;
        private boolean thirdPerson;
        private boolean wasdMouse = true;
        private String message = "Find the gold coins. E possesses your pig; SPACE makes it fly!";
        private long messageUntil = System.currentTimeMillis() + 7000;
        private int coinsCollected;
        private int lastMouseX = -1;
        private int lastMouseY = -1;

        GamePanel() {
            setPreferredSize(new Dimension(1100, 700));
            setFocusable(true);
            setBackground(new Color(104, 180, 231));
            addStartingCoins();
            addKeyListener(new KeyAdapter() {
                @Override public void keyPressed(KeyEvent event) {
                    int key = event.getKeyCode();
                    if (down.add(key)) handlePressed(key);
                }
                @Override public void keyReleased(KeyEvent event) {
                    down.remove(event.getKeyCode());
                }
            });
            addMouseMotionListener(new MouseMotionAdapter() {
                @Override public void mouseMoved(MouseEvent event) {
                    if (lastMouseX >= 0 && wasdMouse) {
                        yaw += (event.getX() - lastMouseX) * 0.004;
                        pitch -= (event.getY() - lastMouseY) * 0.003;
                        pitch = clamp(pitch, -1.25, 0.85);
                    }
                    lastMouseX = event.getX();
                    lastMouseY = event.getY();
                }
            });
            timer = new Timer(16, event -> {
                updateGame();
                repaint();
            });
            timer.start();
        }

        private void addStartingCoins() {
            double[][] positions = {
                {8, 8}, {-8, 12}, {15, 22}, {-15, 26}, {4, 35}, {-6, 42},
                {24, 48}, {-22, 55}, {10, 66}, {-12, 72}, {30, 84}, {-30, 93},
                {0, 108}, {20, 124}, {-22, 138}, {8, 151}, {40, 165}, {-38, 176},
                {56, 202}, {-54, 215}, {15, 235}, {-25, 250}, {78, 280}, {-80, 294}
            };
            for (double[] point : positions) coins.add(new Coin(point[0], point[1]));
        }

        private void handlePressed(int key) {
            if (key == KeyEvent.VK_E) {
                pig = !pig;
                verticalSpeed = 0;
                tell(pig ? "Pig possessed! SPACE to fly, but watch the heat." : "Human mode. The pig waits right here.");
            } else if (key == KeyEvent.VK_C) {
                thirdPerson = !thirdPerson;
                tell(thirdPerson ? "Third-person view" : "First-person view");
            } else if (key == KeyEvent.VK_OPEN_BRACKET) {
                fov = Math.max(50.0, fov - 5.0);
            } else if (key == KeyEvent.VK_CLOSE_BRACKET) {
                fov = Math.min(110.0, fov + 5.0);
            } else if (key == KeyEvent.VK_M) {
                wasdMouse = !wasdMouse;
                lastMouseX = -1;
                tell(wasdMouse ? "Mouse look on — move the mouse to look around" : "Mouse look off — use the arrow keys");
            } else if (key == KeyEvent.VK_U) {
                buyUpgrade();
            } else if (key == KeyEvent.VK_LEFT) {
                yaw -= 0.12;
            } else if (key == KeyEvent.VK_RIGHT) {
                yaw += 0.12;
            } else if (key == KeyEvent.VK_UP) {
                pitch = clamp(pitch + 0.08, -1.25, 0.85);
            } else if (key == KeyEvent.VK_DOWN) {
                pitch = clamp(pitch - 0.08, -1.25, 0.85);
            }
        }

        private void buyUpgrade() {
            if (Math.hypot(x, z) > 13.0) {
                tell("Visit the glowing workshop at the start to buy equipment.");
            } else if (rules.upgradeLevel == 4) {
                tell("All flight equipment installed!");
            } else if (rules.money < rules.upgradeCost()) {
                tell("The workshop needs $" + rules.upgradeCost() + ". Collect more coins!");
            } else {
                rules.buyUpgrade();
                tell("Upgrade installed! Flight thrust increased; overheating slows down.");
            }
        }

        private void updateGame() {
            long now = System.nanoTime();
            double dt = Math.min(0.04, (now - lastFrame) / 1_000_000_000.0);
            lastFrame = now;
            double forward = (down.contains(KeyEvent.VK_W) ? 1.0 : 0.0)
                    - (down.contains(KeyEvent.VK_S) ? 1.0 : 0.0);
            double sideways = (down.contains(KeyEvent.VK_D) ? 1.0 : 0.0)
                    - (down.contains(KeyEvent.VK_A) ? 1.0 : 0.0);
            double speed = pig ? 13.0 + rules.upgradeLevel * 1.1 : 5.0;
            x += (Math.sin(yaw) * forward + Math.cos(yaw) * sideways) * speed * dt;
            z += (Math.cos(yaw) * forward - Math.sin(yaw) * sideways) * speed * dt;

            boolean thrust = pig && down.contains(KeyEvent.VK_SPACE) && !rules.overheated;
            boolean wasOverheated = rules.overheated;
            rules.updateHeat(dt, thrust);
            if (!wasOverheated && rules.overheated) {
                tell("OVERHEAT! Release SPACE and let the flight rig cool.");
            } else if (wasOverheated && !rules.overheated) {
                tell("Flight rig cooled — you can boost again.");
            }
            if (pig) {
                if (thrust) verticalSpeed += (rules.flightThrust() - 9.8) * dt;
                else verticalSpeed -= 9.8 * dt;
                y += verticalSpeed * dt;
                if (y <= 0) {
                    y = 0;
                    verticalSpeed = 0;
                }
            } else {
                y = 0;
                verticalSpeed = 0;
            }

            for (Coin coin : coins) {
                if (!coin.taken && Math.hypot(x - coin.x, z - coin.z) < 2.5 && y < 6) {
                    coin.taken = true;
                    rules.money += 10;
                    coinsCollected++;
                    tell("Coin collected: +$10  |  Workshop upgrades cost $" + rules.upgradeCost());
                }
            }
            if (pig && rules.reachSpace(y)) {
                tell("YOU MADE IT TO SPACE! You win — free-fly and keep playing!");
            }
        }

        private void tell(String text) {
            message = text;
            messageUntil = System.currentTimeMillis() + 4500;
        }

        @Override protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Camera camera = camera();
            drawSky(g, camera);
            List<Face> faces = buildScene();
            for (Face face : faces) face.depth = averageDepth(face, camera);
            Collections.sort(faces, new Comparator<Face>() {
                @Override public int compare(Face a, Face b) {
                    return Double.compare(b.depth, a.depth);
                }
            });
            for (Face face : faces) drawFace(g, face, camera);
            drawHud(g);
            g.dispose();
        }

        private Camera camera() {
            Camera camera = new Camera();
            camera.yaw = yaw;
            camera.pitch = pitch;
            if (thirdPerson) {
                double distance = pig ? 7.0 : 5.5;
                camera.x = x - Math.sin(yaw) * distance;
                camera.y = y + (pig ? 3.6 : 2.8);
                camera.z = z - Math.cos(yaw) * distance;
                camera.pitch = -0.12;
            } else {
                camera.x = x;
                camera.y = y + (pig ? 1.45 : 1.65);
                camera.z = z;
                if (pig) {
                    camera.x += Math.sin(yaw) * 1.32;
                    camera.z += Math.cos(yaw) * 1.32;
                }
            }
            return camera;
        }

        private void drawSky(Graphics2D g, Camera camera) {
            int h = getHeight();
            Color top = y > 110 ? new Color(8, 12, 39) : new Color(61, 151, 220);
            Color bottom = y > 110 ? new Color(42, 34, 92) : new Color(196, 227, 236);
            g.setPaint(new GradientPaint(0, 0, top, 0, h, bottom));
            g.fillRect(0, 0, getWidth(), h);
            if (y > 110) {
                g.setColor(new Color(255, 255, 255, 210));
                for (int i = 0; i < 100; i++) {
                    int sx = Math.floorMod(i * 137 + (int) (camera.yaw * 40), Math.max(1, getWidth()));
                    int sy = Math.floorMod(i * 83, Math.max(1, h));
                    g.fillOval(sx, sy, 2, 2);
                }
                g.setColor(new Color(245, 251, 255));
                g.setFont(new Font("SansSerif", Font.BOLD, 15));
                g.drawString("STRATOSPHERE  //  " + Math.round(y) + " m", 24, 85);
            } else {
                g.setColor(new Color(255, 255, 255, 120));
                g.fillOval(getWidth() - 175, 65, 72, 72);
            }
        }

        private List<Face> buildScene() {
            List<Face> faces = new ArrayList<Face>();
            double cx = Math.floor(x / 20.0) * 20.0;
            double cz = Math.floor(z / 20.0) * 20.0;
            for (int gx = -6; gx <= 6; gx++) {
                for (int gz = -6; gz <= 9; gz++) {
                    double tx = cx + gx * 20;
                    double tz = cz + gz * 20;
                    Color grass = ((gx + gz) & 1) == 0
                            ? new Color(85, 156, 75) : new Color(79, 148, 70);
                    quad(faces, new V(tx, 0, tz), new V(tx + 20, 0, tz),
                            new V(tx + 20, 0, tz + 20), new V(tx, 0, tz + 20), grass);
                }
            }
            addWorkshop(faces);
            for (Coin coin : coins) {
                if (!coin.taken) {
                    double bob = Math.sin(System.currentTimeMillis() / 240.0 + coin.x) * 0.22;
                    addCube(faces, coin.x, 1.35 + bob, coin.z, 0.48, 0.48, 0.12, GOLD, 0);
                }
            }
            addPigOrHuman(faces);
            return faces;
        }

        private void addWorkshop(List<Face> faces) {
            addCube(faces, 0, 0.3, 0, 4.0, 0.3, 4.0, new Color(83, 87, 102), 0);
            addCube(faces, 0, 1.3, 0, 1.8, 1.0, 1.8, new Color(43, 50, 65), 0);
            addCube(faces, 0, 2.5, 0, 0.22, 0.12, 0.22, new Color(79, 235, 198), 0);
            addCube(faces, -2.5, 1.0, 0, 0.2, 0.9, 0.2, new Color(83, 221, 185), 0);
            addCube(faces, 2.5, 1.0, 0, 0.2, 0.9, 0.2, new Color(83, 221, 185), 0);
        }

        private void addPigOrHuman(List<Face> faces) {
            if (pig) {
                addPigCube(faces, 0, 0.9, 0, 0.62, 0.48, 0.82, new Color(239, 142, 158));
                addPigCube(faces, 0, 1.43, 0.72, 0.46, 0.42, 0.4, new Color(247, 163, 174));
                addPigCube(faces, 0, 1.28, 1.13, 0.28, 0.18, 0.18, new Color(209, 92, 117));
                addPigCube(faces, -0.3, 1.92, 0.67, 0.12, 0.22, 0.12, new Color(219, 112, 132));
                addPigCube(faces, 0.3, 1.92, 0.67, 0.12, 0.22, 0.12, new Color(219, 112, 132));
                addPigCube(faces, -0.27, 1.55, 1.08, 0.06, 0.07, 0.05, Color.BLACK);
                addPigCube(faces, 0.27, 1.55, 1.08, 0.06, 0.07, 0.05, Color.BLACK);
                for (double lx : new double[] {-0.4, 0.4}) {
                    for (double lz : new double[] {-0.55, 0.55}) {
                        addPigCube(faces, lx, 0.32, lz, 0.14, 0.32, 0.14, new Color(207, 104, 128));
                    }
                }
                if (rules.upgradeLevel > 0) {
                    addPigCube(faces, 0, 1.15, -0.78, 0.48, 0.48, 0.25, new Color(67, 77, 96));
                    addPigCube(faces, 0, 1.4, -1.02, 0.34, 0.15, 0.18, new Color(255, 147, 57));
                }
                if (rules.upgradeLevel > 1) {
                    addPigCube(faces, -0.72, 1.2, -0.1, 0.48, 0.08, 0.48, new Color(75, 196, 226));
                    addPigCube(faces, 0.72, 1.2, -0.1, 0.48, 0.08, 0.48, new Color(75, 196, 226));
                }
            } else {
                addCube(faces, x, 1.45, z, 0.32, 0.48, 0.25, new Color(56, 88, 145), yaw);
                addCube(faces, x, 2.1, z, 0.23, 0.23, 0.23, new Color(231, 190, 151), yaw);
                addCube(faces, x, 0.65, z, 0.17, 0.55, 0.16, new Color(40, 43, 56), yaw);
                double companionX = x + Math.cos(yaw) * 1.7;
                double companionZ = z - Math.sin(yaw) * 1.7;
                addPigCubeAt(faces, companionX, 0, companionZ, yaw,
                        0, 0.9, 0, 0.52, 0.4, 0.7, new Color(239, 142, 158));
                addPigCubeAt(faces, companionX, 0, companionZ, yaw,
                        0, 1.38, 0.6, 0.4, 0.36, 0.34, new Color(247, 163, 174));
                addPigCubeAt(faces, companionX, 0, companionZ, yaw,
                        0, 1.24, 0.96, 0.25, 0.15, 0.14, new Color(209, 92, 117));
            }
        }

        private void addPigCube(List<Face> faces, double lx, double ly, double lz,
                                double hx, double hy, double hz, Color color) {
            addPigCubeAt(faces, x, y, z, yaw, lx, ly, lz, hx, hy, hz, color);
        }

        private void addPigCubeAt(List<Face> faces, double centerX, double centerY,
                                  double centerZ, double angle, double lx, double ly,
                                  double lz, double hx, double hy, double hz, Color color) {
            double px = centerX + lx * Math.cos(angle) + lz * Math.sin(angle);
            double pz = centerZ - lx * Math.sin(angle) + lz * Math.cos(angle);
            addCube(faces, px, centerY + ly, pz, hx, hy, hz, color, angle);
        }

        private void addCube(List<Face> faces, double x, double y, double z,
                             double hx, double hy, double hz, Color color, double angle) {
            V[] v = new V[8];
            double[] sx = {-hx, hx, hx, -hx, -hx, hx, hx, -hx};
            double[] sy = {-hy, -hy, hy, hy, -hy, -hy, hy, hy};
            double[] sz = {-hz, -hz, -hz, -hz, hz, hz, hz, hz};
            for (int i = 0; i < 8; i++) {
                double rx = sx[i] * Math.cos(angle) + sz[i] * Math.sin(angle);
                double rz = -sx[i] * Math.sin(angle) + sz[i] * Math.cos(angle);
                v[i] = new V(x + rx, y + sy[i], z + rz);
            }
            face(faces, v, new int[] {0, 1, 2, 3}, shade(color, 0.72));
            face(faces, v, new int[] {4, 7, 6, 5}, shade(color, 0.9));
            face(faces, v, new int[] {0, 4, 5, 1}, shade(color, 0.62));
            face(faces, v, new int[] {3, 2, 6, 7}, shade(color, 1.0));
            face(faces, v, new int[] {1, 5, 6, 2}, shade(color, 0.83));
            face(faces, v, new int[] {0, 3, 7, 4}, shade(color, 0.55));
        }

        private void quad(List<Face> faces, V a, V b, V c, V d, Color color) {
            Face face = new Face(new V[] {a, b, c, d}, color);
            faces.add(face);
        }

        private void face(List<Face> faces, V[] vertices, int[] indices, Color color) {
            V[] points = new V[indices.length];
            for (int i = 0; i < indices.length; i++) points[i] = vertices[indices[i]];
            faces.add(new Face(points, color));
        }

        private void drawFace(Graphics2D g, Face face, Camera camera) {
            Polygon polygon = new Polygon();
            for (V vertex : face.vertices) {
                V p = project(vertex, camera);
                if (p == null) return;
                polygon.addPoint((int) p.x, (int) p.y);
            }
            g.setColor(face.color);
            g.fillPolygon(polygon);
            g.setColor(new Color(0, 0, 0, 22));
            g.setStroke(new BasicStroke(1f));
            g.drawPolygon(polygon);
        }

        private double averageDepth(Face face, Camera camera) {
            double depth = 0;
            for (V vertex : face.vertices) depth += cameraDepth(vertex, camera);
            return depth / face.vertices.length;
        }

        private double cameraDepth(V point, Camera camera) {
            double dx = point.x - camera.x;
            double dy = point.y - camera.y;
            double dz = point.z - camera.z;
            double forward = dx * Math.sin(camera.yaw) + dz * Math.cos(camera.yaw);
            return dy * Math.sin(camera.pitch) + forward * Math.cos(camera.pitch);
        }

        private V project(V point, Camera camera) {
            double dx = point.x - camera.x;
            double dy = point.y - camera.y;
            double dz = point.z - camera.z;
            double sinY = Math.sin(camera.yaw), cosY = Math.cos(camera.yaw);
            double right = dx * cosY - dz * sinY;
            double forward = dx * sinY + dz * cosY;
            double sinP = Math.sin(camera.pitch), cosP = Math.cos(camera.pitch);
            double up = dy * cosP - forward * sinP;
            double depth = dy * sinP + forward * cosP;
            if (depth < 0.45) return null;
            double focal = getWidth() / (2.0 * Math.tan(Math.toRadians(fov / 2.0)));
            return new V(getWidth() / 2.0 + right * focal / depth,
                    getHeight() / 2.0 - up * focal / depth, depth);
        }

        private void drawHud(Graphics2D g) {
            g.setFont(new Font("SansSerif", Font.BOLD, 16));
            panel(g, 18, 18, 290, 137);
            g.setColor(new Color(128, 255, 222));
            g.drawString("PIG//PILOT", 34, 44);
            g.setColor(Color.WHITE);
            g.setFont(new Font("SansSerif", Font.PLAIN, 14));
            g.drawString((pig ? "PIG" : "HUMAN") + "  |  " + (thirdPerson ? "THIRD" : "FIRST") + " PERSON", 34, 68);
            g.drawString("Cash  $" + rules.money + "     Flight rig  Lv." + rules.upgradeLevel, 34, 91);
            g.drawString("Altitude  " + Math.round(y) + " m     FOV  " + Math.round(fov) + "°", 34, 114);
            g.drawString("Coins  " + coinsCollected + "     Goal  " + (rules.won ? "SPACE REACHED" : "180 m"), 34, 137);

            panel(g, getWidth() - 275, 18, 252, 99);
            g.setColor(Color.WHITE);
            g.drawString("FLIGHT HEAT", getWidth() - 255, 44);
            int barX = getWidth() - 255, barY = 58, barW = 212;
            g.setColor(new Color(40, 45, 58));
            g.fillRoundRect(barX, barY, barW, 18, 9, 9);
            Color heatColor = rules.overheated ? new Color(255, 65, 48)
                    : rules.heat > 70 ? new Color(255, 160, 50) : new Color(76, 222, 171);
            g.setColor(heatColor);
            g.fillRoundRect(barX, barY, (int) (barW * rules.heat / rules.heatLimit), 18, 9, 9);
            g.setColor(Color.WHITE);
            g.setFont(new Font("SansSerif", Font.PLAIN, 12));
            g.drawString(rules.overheated ? "OVERHEATED — cool down" : Math.round(rules.heat) + "%", barX, 96);

            panel(g, 18, getHeight() - 110, getWidth() - 36, 90);
            g.setColor(new Color(245, 245, 250));
            g.setFont(new Font("SansSerif", Font.BOLD, 13));
            g.drawString("WASD move   SPACE fly   E possess   C POV   [ ] FOV   M mouse look   U upgrade at workshop", 34, getHeight() - 78);
            g.setFont(new Font("SansSerif", Font.PLAIN, 13));
            String line = System.currentTimeMillis() < messageUntil ? message
                    : "Workshop at spawn: buy flight gear with U. Coins are worth $10. Reach 180 m to win; the world stays open!";
            g.drawString(line, 34, getHeight() - 49);
            if (rules.won) {
                g.setFont(new Font("SansSerif", Font.BOLD, 25));
                g.setColor(new Color(255, 232, 130));
                String win = "SPACE!  YOU WIN — KEEP FLYING";
                int sw = g.getFontMetrics().stringWidth(win);
                g.drawString(win, (getWidth() - sw) / 2, 175);
            }
        }

        private void panel(Graphics2D g, int px, int py, int w, int h) {
            g.setColor(new Color(12, 19, 33, 196));
            g.fillRoundRect(px, py, w, h, 16, 16);
            g.setColor(new Color(125, 230, 214, 125));
            g.drawRoundRect(px, py, w, h, 16, 16);
        }

        private static Color shade(Color color, double factor) {
            return new Color((int) Math.min(255, color.getRed() * factor),
                    (int) Math.min(255, color.getGreen() * factor),
                    (int) Math.min(255, color.getBlue() * factor));
        }

        private static double clamp(double value, double min, double max) {
            return Math.max(min, Math.min(max, value));
        }
    }

    private static final class Coin {
        final double x;
        final double z;
        boolean taken;
        Coin(double x, double z) { this.x = x; this.z = z; }
    }

    private static final class Face {
        final V[] vertices;
        final Color color;
        double depth;
        Face(V[] vertices, Color color) {
            this.vertices = vertices;
            this.color = color;
        }
    }

    private static final class Camera {
        double x, y, z, yaw, pitch;
    }

    private static final class V {
        final double x, y, z;
        V(double x, double y, double z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }
}
