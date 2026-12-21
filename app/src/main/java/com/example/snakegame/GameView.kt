package com.example.snakegame

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import kotlin.random.Random

class GameView(context: Context, attrs: AttributeSet?) : SurfaceView(context, attrs), SurfaceHolder.Callback, Runnable {

    // ===== ПОТОК =====
    private var thread: Thread? = null
    private var isRunning = false

    // ===== ПАРАМЕТРЫ ПОЛЯ =====
    private val GRID_SIZE = 20
    private var cellSize = 0f
    private var offsetX = 0f
    private var offsetY = 0f

    // ===== КИСТИ =====
    private val fieldPaint = Paint().apply {
        color = Color.parseColor("#0A1E3F")
        style = Paint.Style.FILL
    }
    private val fieldBorderPaint = Paint().apply {
        color = Color.CYAN
        style = Paint.Style.STROKE
        strokeWidth = 6f
        isAntiAlias = true
    }
    private val gridPaint = Paint().apply {
        color = Color.parseColor("#2A3E5F")
        style = Paint.Style.STROKE
        strokeWidth = 1f
        isAntiAlias = true
    }
    private val snakeBodyPaint = Paint().apply {
        color = Color.GREEN
        style = Paint.Style.FILL
        isAntiAlias = true
    }
    private val snakeHeadPaint = Paint().apply {
        color = Color.parseColor("#90EE90")
        style = Paint.Style.FILL
        isAntiAlias = true
    }
    private val foodPaint = Paint().apply {
        color = Color.RED
        style = Paint.Style.FILL
        isAntiAlias = true
    }
    private val scorePaint = Paint().apply {
        color = Color.WHITE
        textSize = 60f
        typeface = android.graphics.Typeface.DEFAULT_BOLD
        isAntiAlias = true
        setShadowLayer(4f, 2f, 2f, Color.BLACK)
    }
    private val gameOverPaint = Paint().apply {
        color = Color.WHITE
        textSize = 80f
        typeface = android.graphics.Typeface.DEFAULT_BOLD
        textAlign = Paint.Align.CENTER
        isAntiAlias = true
        setShadowLayer(4f, 2f, 2f, Color.BLACK)
    }
    private val gameOverBorderPaint = Paint().apply {
        color = Color.RED
        style = Paint.Style.STROKE
        strokeWidth = 10f
        isAntiAlias = true
    }
    // НОВАЯ кисть для подсказки о перезапуске
    private val restartPaint = Paint().apply {
        color = Color.WHITE
        textSize = 40f
        textAlign = Paint.Align.CENTER
        isAntiAlias = true
    }

    // ===== ЗМЕЙКА И ЕДА =====
    private val snake = mutableListOf<Pair<Int, Int>>()
    private var foodX = 0
    private var foodY = 0
    private var direction = Direction.RIGHT
    private var nextDirection = Direction.RIGHT

    // ===== ПАРАМЕТРЫ ИГРЫ =====
    private var score = 0
    private var gameOver = false
    private var moveCounter = 0
    private val MOVE_DELAY = 10

    init {
        post {
            val topMargin = 120
            val bottomMargin = 40
            val availableHeight = height - topMargin - bottomMargin
            val fieldSize = minOf(width, availableHeight)
            cellSize = fieldSize.toFloat() / GRID_SIZE
            offsetX = (width - fieldSize) / 2f
            offsetY = topMargin.toFloat()
        }

        holder.addCallback(this)

        createSnake()
        spawnFood()
    }

    // ===== НОВЫЙ МЕТОД: создание змейки =====
    private fun createSnake() {
        snake.clear()
        snake.add(Pair(10, 10))
        snake.add(Pair(9, 10))
        snake.add(Pair(8, 10))
        direction = Direction.RIGHT
        nextDirection = Direction.RIGHT
    }

    // ===== НОВЫЙ МЕТОД: сброс игры (ИСПРАВЛЕНИЕ БАГА) =====
    private fun resetGame() {
        score = 0
        gameOver = false
        moveCounter = 0
        createSnake()
        spawnFood()
    }

    fun startGame() {
        isRunning = true
        thread = Thread(this).apply { start() }
    }

    fun stopGame() {
        isRunning = false
        try {
            thread?.join()
        } catch (e: InterruptedException) {
            e.printStackTrace()
        }
    }

    override fun run() {
        while (isRunning) {
            update()
            draw()
            try {
                Thread.sleep(16)
            } catch (e: InterruptedException) {
                e.printStackTrace()
            }
        }
    }

    private fun update() {
        if (gameOver) return

        moveCounter++
        if (moveCounter < MOVE_DELAY) return
        moveCounter = 0

        direction = nextDirection

        val head = snake[0]
        val newHead = when (direction) {
            Direction.UP -> Pair(head.first, head.second - 1)
            Direction.DOWN -> Pair(head.first, head.second + 1)
            Direction.LEFT -> Pair(head.first - 1, head.second)
            Direction.RIGHT -> Pair(head.first + 1, head.second)
        }

        if (newHead.first < 0 || newHead.first >= GRID_SIZE ||
            newHead.second < 0 || newHead.second >= GRID_SIZE) {
            gameOver = true
            return
        }

        if (snake.contains(newHead)) {
            gameOver = true
            return
        }

        snake.add(0, newHead)

        if (newHead.first == foodX && newHead.second == foodY) {
            score++
            spawnFood()
        } else {
            snake.removeAt(snake.size - 1)
        }
    }

    private fun draw() {
        if (!holder.surface.isValid) return
        val canvas = holder.lockCanvas() ?: return

        canvas.drawColor(Color.BLACK)

        val fieldRight = offsetX + GRID_SIZE * cellSize
        val fieldBottom = offsetY + GRID_SIZE * cellSize

        canvas.drawRect(offsetX, offsetY, fieldRight, fieldBottom, fieldPaint)
        canvas.drawRect(offsetX, offsetY, fieldRight, fieldBottom, fieldBorderPaint)

        for (i in 0..GRID_SIZE) {
            val x = offsetX + i * cellSize
            val y = offsetY + i * cellSize
            canvas.drawLine(x, offsetY, x, fieldBottom, gridPaint)
            canvas.drawLine(offsetX, y, fieldRight, y, gridPaint)
        }

        canvas.drawText("Счёт: $score", offsetX + 20f, offsetY - 40f, scorePaint)

        val foodCx = offsetX + foodX * cellSize + cellSize / 2
        val foodCy = offsetY + foodY * cellSize + cellSize / 2
        canvas.drawCircle(foodCx, foodCy, cellSize / 2 - 2f, foodPaint)

        for ((index, segment) in snake.withIndex()) {
            val x = offsetX + segment.first * cellSize + 2f
            val y = offsetY + segment.second * cellSize + 2f
            val size = cellSize - 4f
            val paint = if (index == 0) snakeHeadPaint else snakeBodyPaint
            canvas.drawRoundRect(x, y, x + size, y + size, 6f, 6f, paint)
        }

        if (gameOver) {
            canvas.drawRect(offsetX, offsetY, fieldRight, fieldBottom, gameOverBorderPaint)
            canvas.drawText("GAME OVER", width / 2f, height / 2f, gameOverPaint)
            // НОВАЯ подсказка
            canvas.drawText("Коснитесь для перезапуска", width / 2f, height / 2f + 100f, restartPaint)
        }

        holder.unlockCanvasAndPost(canvas)
    }

    private fun spawnFood() {
        var newX: Int
        var newY: Int
        do {
            newX = Random.nextInt(GRID_SIZE)
            newY = Random.nextInt(GRID_SIZE)
        } while (snake.contains(Pair(newX, newY)))
        foodX = newX
        foodY = newY
    }

    // ===== СВАЙПЫ + ПЕРЕЗАПУСК (ИСПРАВЛЕНИЕ БАГА) =====
    private var startX = 0f
    private var startY = 0f

    override fun onTouchEvent(event: MotionEvent?): Boolean {
        if (event == null) return false

        // ИСПРАВЛЕНО: если игра окончена — любой тап перезапускает
        if (gameOver) {
            if (event.actionMasked == MotionEvent.ACTION_UP) {
                resetGame()
            }
            return true
        }

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                startX = event.x
                startY = event.y
            }
            MotionEvent.ACTION_UP -> {
                val dx = event.x - startX
                val dy = event.y - startY
                val absDx = Math.abs(dx)
                val absDy = Math.abs(dy)

                if (absDx > absDy) {
                    if (dx > 0 && direction != Direction.LEFT) {
                        nextDirection = Direction.RIGHT
                    } else if (dx < 0 && direction != Direction.RIGHT) {
                        nextDirection = Direction.LEFT
                    }
                } else {
                    if (dy > 0 && direction != Direction.UP) {
                        nextDirection = Direction.DOWN
                    } else if (dy < 0 && direction != Direction.DOWN) {
                        nextDirection = Direction.UP
                    }
                }
            }
        }
        return true
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        startGame()
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        stopGame()
    }
}