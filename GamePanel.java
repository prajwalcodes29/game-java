import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.Random;

public class GamePanel extends JPanel implements Runnable, KeyListener {
    private static final int WIDTH = 800;
    private static final int HEIGHT = 600;
    private static final int PLAYER_SPEED = 5;
    private static final int MAX_BULLETS = 4;
    private static final int SHOOT_COOLDOWN = 10;
    private static final int MAX_LIVES = 3;
    private static final int INVULNERABLE_TIME = 90;

    private final Thread gamThread;
    private final ArrayList<Bullet> bullets = new ArrayList<>();
    private final ArrayList<Enemy> enemies = new ArrayList<>();
    private final ArrayList<Particle> particles = new ArrayList<>();
    private final Random random = new Random();

    private int playerX = WIDTH / 2 - 30;
    private int playerY = HEIGHT - 80;
    private int playerHeight = 50;
    private int playerWidth = 40;
    private boolean up, down, left, right, shooting;
    private int score = 0;
    private int enemySpawnTimer = 0;
    private int backgroundOffset = 0;
    private int shootCooldown = 0;
    private int lives = MAX_LIVES;
    private boolean invulnerable = false;
    private int invulnerableTimer = 0;
    private boolean gameOver = false;
    private boolean blastActive = false;
    private int blastTimer = 0;
    private int blastX;
    private int blastY;
    private final Font uiFont = new Font("MonoSpaced", Font.BOLD, 18);

    public GamePanel() {
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        setBackground(Color.BLACK);
        setFocusable(true);
        addKeyListener(this);
        gamThread = new Thread(this);
        gamThread.start();
    }

    @Override
    public void run() {
        while (true) {
            updateGame();
            repaint();
            ;
            try {
                Thread.sleep(16);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    private void updateGame() {
        if (gameOver) {
            for (Iterator<Particle> it = particles.iterator(); it.hasNext();) {
                Particle p = it.next();
                p.update();
                if (p.isDead()) {
                    it.remove();
                }
            }
            backgroundOffset = (backgroundOffset + 1) % 40;
            return;
        }

        if (up)
            playerY -= PLAYER_SPEED;
        if (down)
            playerY += PLAYER_SPEED;
        if (left)
            playerX -= PLAYER_SPEED;
        if (right)
            playerX += PLAYER_SPEED;

        playerX = Math.max(0, Math.min(WIDTH - playerWidth, playerX));
        playerY = Math.max(0, Math.min(HEIGHT - playerHeight, playerY));

        if (shootCooldown > 0) {
            shootCooldown--;
        }

        if (shooting && shootCooldown == 0 && bullets.size() < MAX_BULLETS) {
            fireBullet();
            shootCooldown = SHOOT_COOLDOWN;
        }

        for (Iterator<Bullet> it = bullets.iterator(); it.hasNext();) {
            Bullet bullet = it.next();
            bullet.y -= bullet.speed;
            if (bullet.y < -10) {
                it.remove();
            }
        }

        enemySpawnTimer++;
        if (enemySpawnTimer > 40) {
            spawnEnemy();
            enemySpawnTimer = 0;
        }

        for (Iterator<Enemy> it = enemies.iterator(); it.hasNext();) {
            Enemy enemy = it.next();
            enemy.y += enemy.speed;
            if (enemy.y > HEIGHT + 40) {
                it.remove();
            }
        }

        for (Iterator<Bullet> bulletIt = bullets.iterator(); bulletIt.hasNext();) {
            Bullet bullet = bulletIt.next();
            for (Iterator<Enemy> enenyIt = enemies.iterator(); enenyIt.hasNext();) {
                Enemy enemy = enenyIt.next();
                if (bullet.intersects(enemy)) {
                    spawnExplosion(enemy.x + enemy.size / 2.0, enemy.y + enemy.size / 2.0, enemy.size / 10);
                    bulletIt.remove();
                    enenyIt.remove();
                    score += 10;
                    break;
                }
            }
        }

        Rectangle playerRect = new Rectangle(playerX, playerY, playerWidth, playerHeight);
        for (Iterator<Enemy> it = enemies.iterator(); it.hasNext();) {
            Enemy enemy = it.next();
            Rectangle enemyRect = new Rectangle(enemy.x, enemy.y, enemy.size, enemy.size);
            if (playerRect.intersects(enemyRect) && !invulnerable) {
                spawnExplosion(playerX + playerWidth / 2.0, playerY + playerHeight / 2.0, 15);
                it.remove();
                lives--;
                invulnerable = true;
                invulnerableTimer = INVULNERABLE_TIME;
                if (lives <= 0) {
                    gameOver = true;
                    spawnExplosion(playerX + playerWidth / 2.0, playerY + playerHeight / 2.0, 40);
                }
                break;
            }
        }

        if (invulnerable) {
            invulnerableTimer--;
            if (invulnerableTimer <= 0) {
                invulnerable = false;
            }
        }

        backgroundOffset = (backgroundOffset + 1) % 40;

        if (blastActive) {
            blastTimer--;
            if (blastTimer <= 0) {
                blastActive = false;
            }
        }

        for (Iterator<Particle> it = particles.iterator(); it.hasNext();) {
            Particle p = it.next();
            p.update();
            if (p.isDead()) {
                it.remove();
            }
        }
    }

    private void fireBullet() {
        bullets.add(new Bullet(playerX + playerWidth / 2 - 3, playerY));
    }

    private void spawnEnemy() {

        int size = 20 + random.nextInt(20);
        int x = random.nextInt(WIDTH - size);
        enemies.add(new Enemy(x, -size, size));
    }

    public void blast() {
        if (!enemies.isEmpty()) {
            score += enemies.size() * 20;
            enemies.clear();
            blastActive = true;
            blastTimer = 30;
            blastX = playerX + playerWidth / 2;
            blastY = playerY + playerHeight / 2;
            spawnExplosion(blastX, blastY, 30);
        }
    }

    private void spawnExplosion(double cx, double cy, int intensity) {
        int count = 20 + intensity * 2;
        for (int i = 0; i < count; i++) {
            double angle = random.nextDouble() * 2 * Math.PI;
            double speed = 1.5 + random.nextDouble() * 4.5;
            double vx = Math.cos(angle) * speed;
            double vy = Math.sin(angle) * speed - 1.5;

            Color color;
            float r = random.nextFloat();
            if (r < 0.5f) {
                color = new Color(255, 200 + random.nextInt(56), 0);
            } else if (r < 0.8f) {
                color = new Color(255, 100 + random.nextInt(100), 0);
            } else {
                color = new Color(200 + random.nextInt(56), 20, 0);
            }

            int size = 3 + random.nextInt(5);
            float life = 25 + random.nextInt(20);
            particles.add(new Particle(cx, cy, vx, vy, color, life, size));
        }
    }

    @Override

    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g.create();
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setColor(Color.BLACK);
        g2d.fillRect(0, 0, WIDTH, HEIGHT);

        for (int i = 0; i < 80; i++) {
            int x = (i * 37) % WIDTH;
            int y = (i * 53 + backgroundOffset) % HEIGHT;
            g2d.setColor(new Color(200, 200, 255));
            g2d.fillOval(x, y, 2, 2);
        }

        int cx = playerX + playerWidth / 2;
        int cy = playerY + playerHeight / 2;

        boolean drawPlayer = !invulnerable || (invulnerableTimer / 6) % 2 == 0;
        if (drawPlayer) {
            g2d.setColor(new Color(210, 40, 40));
            g2d.fillRoundRect(playerX + 8, playerY + 4, playerWidth - 16, playerHeight + 16, 16, 16);
            g2d.setColor(new Color(170, 20, 20));
            g2d.fillRoundRect(playerX + 12, playerY + 12, playerWidth - 24, playerHeight + 8, 12, 12);

            g2d.setColor(new Color(60, 170, 220));
            g2d.fillRoundRect(cx - 10, playerY + 10, 20, 12, 10, 10);
            g2d.setColor(new Color(255, 255, 255, 180));
            g2d.fillOval(cx - 6, playerY + 12, 12, 8);

            Polygon leftWing = new Polygon();
            leftWing.addPoint(playerX + 6, playerY + 18);
            leftWing.addPoint(playerX - 16, playerY + playerHeight / 2);
            leftWing.addPoint(playerX - 6, playerY + playerHeight + 6);
            leftWing.addPoint(playerX + 10, playerY + playerHeight - 4);
            g2d.setColor(new Color(245, 150, 35));
            g2d.fill(leftWing);

            Polygon rightWing = new Polygon();
            rightWing.addPoint(playerX + playerWidth - 6, playerY + 18);
            rightWing.addPoint(playerX + playerWidth + 16, playerY + playerHeight / 2);
            rightWing.addPoint(playerX + playerWidth + 6, playerY + playerHeight + 6);
            rightWing.addPoint(playerX + playerWidth - 10, playerY + playerHeight - 4);
            g2d.fill(rightWing);

            Polygon tail = new Polygon();
            tail.addPoint(cx - 6, playerY + 4);
            tail.addPoint(cx + 6, playerY + 4);
            tail.addPoint(cx + 8, playerY - 14);
            tail.addPoint(cx - 8, playerY - 14);
            g2d.setColor(new Color(255, 210, 40));
            g2d.fill(tail);

            g2d.setColor(new Color(20, 90, 180));
            g2d.fillRect(playerX + 4, playerY + playerHeight + 6, 8, 10);
            g2d.fillRect(playerX + playerWidth - 12, playerY + playerHeight + 6, 8, 10);

            g2d.setColor(new Color(255, 140, 20));
            g2d.fillRect(playerX + 6, playerY + playerHeight + 14, 4, 6);
            g2d.fillRect(playerX + playerWidth - 10, playerY + playerHeight + 14, 4, 6);
        }

        g2d.setColor(Color.YELLOW);
        for (Bullet bullet : bullets) {
            g2d.fillRect(bullet.x, bullet.y, bullet.width, bullet.height);
        }

        for (Enemy enemy : enemies) {
            int ex = enemy.x;
            int ey = enemy.y;
            int size = enemy.size;

            g2d.setColor(new Color(100, 20, 20));
            g2d.fillPolygon(
                    new int[] { ex + size / 2, ex + size, ex + size, ex + size / 2, ex, ex },
                    new int[] { ey, ey + size / 4, ey + 3 * size / 4, ey + size, ey + 3 * size / 4, ey + size / 4 },
                    6);

            g2d.setColor(new Color(200, 80, 20));
            g2d.fillOval(ex + size / 4, ey + size / 3, size / 2, size / 3);

            g2d.setColor(new Color(80, 20, 20));
            g2d.fillPolygon(
                    new int[] { ex, ex - size / 3, ex },
                    new int[] { ey + size / 3, ey + size / 2, ey + 2 * size / 3 },
                    3);

            g2d.fillPolygon(
                    new int[] { ex + size, ex + size + size / 3, ex + size },
                    new int[] { ey + size / 3, ey + size / 2, ey + 2 * size / 3 },
                    3);
        }

        if (blastActive) {
            int radius = 20 + (30 - blastTimer) * 3;
            g2d.setColor(new Color(255, 180, 0, 120));
            g2d.fillOval(blastX - radius, blastY - radius, radius * 2, radius * 2);
            g2d.setColor(new Color(255, 100, 0, 100));
            g2d.fillOval(blastX - radius / 2, blastY - radius / 2, radius, radius);
        }

        for (Particle p : particles) {
            g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, p.alpha));
            g2d.setColor(p.color);
            g2d.fillOval((int) (p.x - p.size / 2.0), (int) (p.y - p.size / 2.0), p.size, p.size);
        }
        g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1.0f));

        g2d.setColor(Color.WHITE);
        g2d.setFont(uiFont);
        g2d.drawString("Score: " + score + "   Lives: " + lives, 20, 30);
        if (gameOver) {
            g2d.drawString("Game Over", WIDTH / 2 - 55, HEIGHT / 2);
        }

        g2d.dispose();

    }

    @Override
    public void keyPressed(KeyEvent e) {
        switch (e.getKeyCode()) {
            case KeyEvent.VK_W:
            case KeyEvent.VK_UP:
                up = true;
                break;
            case KeyEvent.VK_S:
            case KeyEvent.VK_DOWN:
                down = true;
                break;
            case KeyEvent.VK_A:
            case KeyEvent.VK_LEFT:
                left = true;
                break;
            case KeyEvent.VK_D:
            case KeyEvent.VK_RIGHT:
                right = true;
                break;
            case KeyEvent.VK_SPACE:
                shooting = true;
                break;
        }
    }

    @Override
    public void keyReleased(KeyEvent e) {
        switch (e.getKeyCode()) {
            case KeyEvent.VK_W:
            case KeyEvent.VK_UP:
                up = false;
                break;
            case KeyEvent.VK_S:
            case KeyEvent.VK_DOWN:
                down = false;
                break;
            case KeyEvent.VK_A:
            case KeyEvent.VK_LEFT:
                left = false;
                break;
            case KeyEvent.VK_D:
            case KeyEvent.VK_RIGHT:
                right = false;
                break;
            case KeyEvent.VK_SPACE:
                shooting = false;
                break;
        }
    }

    @Override
    public void keyTyped(KeyEvent e) {
    }

    private static class Bullet {
        int x;
        int y;
        int width = 6;
        int height = 14;
        int speed = 8;

        Bullet(int x, int y) {
            this.x = x;
            this.y = y;
        }

        boolean intersects(Enemy enemy) {
            Rectangle bulletRect = new Rectangle(x, y, width, height);
            Rectangle enemyRect = new Rectangle(enemy.x, enemy.y, enemy.size, enemy.size);
            return bulletRect.intersects(enemyRect);
        }
    }

    private static class Enemy {
        int x;
        int y;
        int size;
        int speed;

        Enemy(int x, int y, int size) {
            this.x = x;
            this.y = y;
            this.size = size;
            this.speed = 2 + new Random().nextInt(3);
        }
    }

    private static class Particle {
        double x, y;
        double vx, vy;
        Color color;
        float alpha; // current transparency (0..1)
        float life; // remaining lifetime in frames
        float maxLife; // initial lifetime (used for fade calculation)
        int size; // diameter of the particle

        Particle(double x, double y, double vx, double vy, Color color, float life, int size) {
            this.x = x;
            this.y = y;
            this.vx = vx;
            this.vy = vy;
            this.color = color;
            this.maxLife = life;
            this.life = life;
            this.alpha = 1.0f;
            this.size = size;
        }

        void update() {
            x += vx;
            y += vy;
            vy += 0.15; // gravity pulls particles down
            life--;
            // fade out based on remaining life
            alpha = Math.max(0, life / maxLife);
        }

        boolean isDead() {
            return life <= 0 || alpha <= 0;
        }
    }

}