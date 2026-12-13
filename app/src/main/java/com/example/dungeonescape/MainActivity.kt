package com.example.dungeonescape

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            DungeonGame()
        }
    }
}

// 敵のデータ
data class Enemy(
    val x: Int,
    val y: Int,
    val hp: Int
)

// 敵生成
fun generateEnemies(
    map: Array<IntArray>,
    floor: Int
): List<Enemy> {

    val positions = mutableListOf<Pair<Int, Int>>()

    for (y in map.indices) {
        for (x in map[y].indices) {

            // 通路且つプレイヤーの初期位置ではないところに配置
            if (map[y][x] == 0 && !(x == 1 && y == 1)) {
                positions.add(Pair(x,y))
            }
        }
    }

    // 配置候補をランダムに並べ替えて、階層と同じ数だけ座標を取り出す
    // 取り出した座標はEnemy型にする
    return positions.shuffled().take(floor).map {
        Enemy(it.first, it.second, 2)
    }
}

// 迷路生成
fun generateMaze(size: Int, keyCount: Int): Array<IntArray> {
    // 最初に全て壁にする
    val maze = Array(size) { IntArray(size) { 1 } }

    // スタート地点
    val startX = 1
    val startY = 1
    maze[startY][startX] = 0

    // DFSで使う方向
    val dx = intArrayOf(0, 0, -2, 2)
    val dy = intArrayOf(-2, 2, 0, 0)

    // 探索する場所を保存する
    val stack = mutableListOf<Pair<Int, Int>>()
    stack.add(Pair(startX, startY))

    while (stack.isNotEmpty()) {
        val current = stack.last()
        val x = current.first
        val y = current.second

        // 4方向をランダムな順番で調べる
        val directions = (0..3).shuffled()
        var moved = false

        for (d in directions) {
            val nx = x + dx[d]
            val ny = y + dy[d]

            // マップの範囲内か確認
            if (nx > 0 && nx < size - 1 && ny > 0 && ny < size -1) {
                // まだ壁なら通路にする
                if (maze[ny][nx] == 1) {
                    // 間の壁も壊す
                    maze[y + dy[d] / 2][x + dx[d]/ 2] = 0
                    maze[ny][nx] = 0

                    stack.add(Pair(nx, ny))
                    moved = true
                    break

                }
            }
        }
        // 進める方向がなければ戻る
        if (!moved) {
            stack.removeAt(stack.lastIndex)
        }
    }
    // スタート地点から各通路までの距離を調べる
    val distance = Array(size) { IntArray(size) { -1 } }
    val parentX = Array(size) { IntArray(size) { -1 } }
    val parentY = Array(size) { IntArray(size) { -1 } }

    val queue = mutableListOf<Pair<Int, Int>>()
    queue.add(Pair(1, 1))
    distance[1][1] = 0
    var farthestX = 1
    var farthestY = 1

    // BFSで通路を探索
    var index = 0
    while (index < queue.size) {
        val current = queue[index]
        index++

        val x = current.first
        val y = current.second

        if (distance[y][x] > distance[farthestY][farthestX]) {
            farthestX = x
            farthestY = y
        }

        val dx = intArrayOf(0, 0, -1, 1)
        val dy = intArrayOf(-1, 1, 0, 0)

        for (d in 0..3) {
            val nx = x + dx[d]
            val ny = y + dy[d]

            if (nx in 1 until size -1 &&
                ny in 1 until size -1 &&
                maze[ny][nx] == 0 &&
                distance[ny][nx] == -1
                ) {
                distance[ny][nx] = distance[y][x] + 1
                parentX[ny][nx] = x
                parentY[ny][nx] = y
                queue.add(Pair(nx, ny))
            }
        }
    }

    // 最も遠い場所をドアにする
    val doorX = farthestX
    val doorY = farthestY

    // スタートからドアまでの道をたどる
    val path = mutableListOf<Pair<Int, Int>>()

    var x = doorX
    var y = doorY

    while (x != 1 || y != 1) {
        path.add(Pair(x, y))

        val previousX = parentX[y][x]
        val previousY = parentY[y][x]

        x = previousX
        y = previousY
    }

    // 道の途中に鍵を配置する
    for (i in 0 until keyCount) {
        val index = path.size * (i + 1) / (keyCount + 1)
        val key = path[index]
        maze[key.second][key.first] = 2
    }

    // ドアを配置する
    maze[doorY][doorX] = 3

    // 鍵とドア以外の通路を集める
    val positions = mutableListOf<Pair<Int, Int>>()

    for (y in maze.indices) {
        for (x in maze[y].indices) {
            if (maze[y][x] == 0) {
                positions.add(Pair(x,y))
            }
        }
    }

    val randomPositions = positions.shuffled()

    // ポーションを2個配置
    for (i in 0 until minOf(2, randomPositions.size)) {
        val potion = randomPositions[i]
        maze[potion.second][potion.first] = 4
    }

    // コインを3個配置
    for ( i in 2 until minOf(5, randomPositions.size)) {
        val coin = randomPositions[i]
        maze[coin.second][coin.first] = 5
    }

    return maze
}

@Composable
// DungeonGameという画面を表示する関数
fun DungeonGame() {
    // 画面の状態
    var gameState by remember { mutableStateOf("title") }

    // 選択した難易度
    var difficulty by remember { mutableStateOf("NORMAL") }

    // 難易度ごとの階層数
    val maxFloor = when (difficulty) {
        "EASY" -> 1
        "NORMAL" -> 3
        "HARD" -> 5
        else -> 3
    }

    // 0 = 床
    // 1 = 壁
    // 2 = 鍵
    // 3 = ドア
    // 4 = ポーション
    // 5 = コイン

    var map by remember{
        mutableStateOf(generateMaze(9, 1))
    }

    // プレイヤーのステータス（初期位置 x=1, y=1）
    var playerX by remember { mutableIntStateOf(1) }
    var playerY by remember { mutableIntStateOf(1) }
    var hp by remember { mutableIntStateOf(3) }
    var maxHp by remember { mutableIntStateOf(3) }
    var level by remember { mutableIntStateOf(1) }
    var exp by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var bestScore by remember { mutableIntStateOf(0) }
    var startTime by remember { mutableStateOf(0L) }
    var clearTime by remember { mutableStateOf(0L) }
    var collectedKeys by remember { mutableIntStateOf(0)}
    var requiredKeys by remember { mutableIntStateOf(1)}
    var floorCount by remember { mutableIntStateOf(1) }

    // 階層に応じた必要な鍵の数
    fun getRequiredKeys(floor: Int): Int {
        return if (difficulty == "HARD" && floor >= 4) {
            2
        } else {
            1
        }
    }

    // 敵のステータス（初期位置 x=7, y=5）
    var enemies by remember {
        mutableStateOf(listOf<Enemy>())
    }

    // 敵の移動・ターン処理
    fun moveEnemy() {
        val updatedEnemies = enemies.toMutableList()

        for (i in updatedEnemies.indices) {
            val enemy = updatedEnemies[i]

            if (enemy.hp <= 0) continue

            val dx = playerX - enemy.x
            val dy = playerY - enemy.y

            var newX = enemy.x
            var newY = enemy.y

            // プレイヤーに近づく方向を決める
            if (abs(dx) > abs(dy)) {
                newX += dx.compareTo(0)
            } else {
                newY += dy.compareTo(0)
            }

            // マップの範囲外なら移動しない
            if (newY !in map.indices || newX !in map[newY].indices) continue

            // 壁なら移動しない
            if (map[newY][newX] == 1) continue

            // プレイヤーがいたら攻撃
            if (newX == playerX && newY == playerY) {
                hp -= 1
                continue
            }

            // 他の敵がいたら移動しない
            if (updatedEnemies.any {
                it.x == newX && it.y == newY && it.hp > 0
                }) continue

            // 敵の座標を更新
            updatedEnemies[i] = enemy.copy(
                x = newX,
                y = newY
            )
        }

        enemies = updatedEnemies

        // HPが0になったらゲームオーバー
        if (hp <= 0) {
            hp = 0
            gameState = "gameover"
        }
    }

    // プレイヤーの攻撃処理
    fun attackEnemy() {
        if (hp <= 0) return

        // 隣接している敵を探す
        var enemyIndex = -1
        var minDistance = Int.MAX_VALUE

        for (i in enemies.indices) {
            val enemy = enemies[i]

            val dx = abs(enemy.x - playerX)
            val dy = abs(enemy.y - playerY)

            // 上下左右に隣接している敵だけを対象にする
            if (dx + dy == 1 && enemy.hp > 0) {
                val distance = dx + dy
                if (distance < minDistance) {
                    minDistance = distance
                    enemyIndex = i
                }
            }
        }

        // 隣接する敵がいなければ終了
        if (enemyIndex == -1) return

        val updatedEnemies = enemies.toMutableList()
        val enemy = updatedEnemies[enemyIndex]

        // 敵にダメージを与える
        updatedEnemies[enemyIndex] = enemy.copy(
            hp = enemy.hp - 1
        )

        // 敵を倒した場合
        if (updatedEnemies[enemyIndex].hp <= 0) {
            updatedEnemies.removeAt(enemyIndex)

            score += 200
            exp += 50

            // レベルアップ
            if (exp >= 100) {
                level += 1
                exp -= 100
                maxHp += 1
                hp = maxHp
            }
        }

        enemies = updatedEnemies

        // 敵のターン
        moveEnemy()
    }

    //プレイヤー移動・ターン処理
    fun movePlayer(dx: Int, dy: Int) {
        if (hp <= 0) return     // ゲームオーバー時

        val newX = playerX + dx
        val newY = playerY + dy

        if (newY !in map.indices || newX !in map[newY].indices) return  // マップ外の時

        val targetTile = map[newY][newX]

        // 壁判定
        if (targetTile == 1) return

        // 敵がいるマスには移動できない
        if (enemies.any {
                it.x == newX && it.y == newY && it.hp > 0
            }) return

        // ドアに入る
        if (targetTile == 3) {
            if (collectedKeys >= requiredKeys) {
                // 最終階層ならゲームクリア
                if (floorCount == maxFloor) {
                    // クリアタイムを記録
                    clearTime = System.currentTimeMillis() - startTime

                    // 最高スコアを更新
                    bestScore = maxOf(bestScore, score)

                    gameState = "clear"
                    return
                }

                // 次の階へ進む
                floorCount += 1

                // 次の階で必要な鍵の数
                requiredKeys = getRequiredKeys(floorCount)

                // 鍵の所持数をリセット
                collectedKeys = 0

                // 次の階層に合わせたサイズで迷路を生成
                val newMapSize = 9 + (floorCount - 1) * 2
                map = generateMaze(newMapSize, requiredKeys)

                // 次の階層に合わせた数の敵を配置
                enemies = generateEnemies(map, floorCount)

                // プレイヤーをスタート地点に戻す
                playerX = 1
                playerY = 1

                return
            } else {
                return
            }
        }

        // 移動・アイテム処理
        when (targetTile) {
            2 -> {              // 移動先のマスが鍵のとき
                collectedKeys += 1           // 鍵を取得する
                map[newY][newX] = 0     // 鍵をマップ上から消す
                map = map.copyOf()
            }

            4 -> {
                // ポーション取得
                if (hp < maxHp) {   // 現在のhpがmaxHpより小さければhp１回復
                    hp += 1
                }
                map[newY][newX] = 0     // ポーションをマップ上から消す
                map = map.copyOf()
            }

            5 -> {
                // コインを取得
                score += 10         // scoreを10獲得
                map[newY][newX] = 0     // コインをマップ上から消す
                map = map.copyOf()
            }
        }

        // プレイヤーを移動
        playerX = newX
        playerY = newY

        // 敵のターン
        moveEnemy()
    }

    // タイトル画面
    if (gameState == "title") {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // タイトル
            Text(
                text = "DUNGEON ESCAPE",
                color = Color.White,
                fontSize = 32.sp
            )

            Spacer(modifier = Modifier.height(40.dp))

            Text(
                text = "SELECT DIFFICULTY",
                color = Color.LightGray,
                fontSize = 18.sp
            )

            Spacer(modifier = Modifier.height(30.dp))

            // 難易度選択
            Button(
                onClick = { difficulty = "EASY" }
            ) {
                Text("EASY")
            }

            Button(
                onClick = { difficulty = "NORMAL" }
            ) {
                Text("NORMAL")
            }

            Button(
                onClick = { difficulty = "HARD" }
            ) {
                Text("HARD")
            }

            Spacer(modifier = Modifier.height(30.dp))

            // 選択中の難易度
            Text(
                text = "Selected: $difficulty",
                color = Color.Yellow
            )

            Spacer(modifier = Modifier.height(20.dp))

            // ゲームスタートボタン
            Button(
                onClick = {
                    hp = 3
                    maxHp = 3
                    level = 1
                    exp = 0
                    score = 0
                    floorCount = 1
                    startTime = System.currentTimeMillis()
                    clearTime = 0L
                    collectedKeys = 0
                    requiredKeys = getRequiredKeys(1)
                    map = generateMaze(9, requiredKeys)
                    enemies = generateEnemies(map, floorCount)
                    playerX = 1
                    playerY = 1
                    gameState = "playing"
                }
            ) {
                Text("START GAME")
            }
        }
    } else if (gameState == "playing") {
        // 縦に並べる
        Column(
            modifier = Modifier
                .fillMaxSize()      // 全画面表示
                .background(Color.Black)    // 背景を黒に設定
                .padding(vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // 画面上部に表示するステータスバー
            // 横に並べる
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp, vertical = 30.dp)   // マップとステータスバーの空間
            ) {
                Text(
                    text = "❤ ".repeat(hp) + "  Lv.$level  Floor: $floorCount  Keys: $collectedKeys/$requiredKeys Score: $score",
                    color = Color.White
                )
            }

            // ゲーム画面
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                for (y in map.indices) {
                    Row {
                        for (x in map[y].indices) {
                            val tile = map[y][x]

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .background(
                                        if (tile == 1) Color.DarkGray
                                        else Color.LightGray
                                    )
                                    .border(0.5.dp, Color.Gray),    // マス目沿って薄い線を描く
                                contentAlignment = Alignment.Center
                            ) {
                                when (tile) {
                                    2 -> Text("🔑", fontSize = 20.sp)
                                    3 -> Text("🚪", fontSize = 20.sp)
                                    4 -> Text("🧪", fontSize = 20.sp)
                                    5 -> Text("🪙", fontSize = 20.sp)
                                }

                                // プレイヤーは🧝で表示
                                if (x == playerX && y == playerY) {
                                    Text("🧝", fontSize = 20.sp)
                                }

                                // そのマスにいる敵を取得
                                val enemy = enemies.firstOrNull {
                                    it.x == x && it.y == y && it.hp > 0
                                }

                                // 👾とその敵のHPを表示
                                if (enemy != null) {
                                    Text("👾${enemy.hp}", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(70.dp))   // マップとボタンの間隔
            // 操作ボタン
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 上ボタン
                Button(
                    onClick = { movePlayer(0, -1) },
                    modifier = Modifier.width(72.dp)
                ) {
                    Text("↑", fontSize = 24.sp)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 左ボタン
                    Button(
                        onClick = { movePlayer(-1, 0) },
                        modifier = Modifier.width(72.dp)
                    ) {
                        Text("←", fontSize = 24.sp)
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    // 攻撃ボタン
                    Button(
                        onClick = { attackEnemy()},
                        modifier = Modifier.width(72.dp)
                    ) {
                        Text("⚔", fontSize = 24.sp)
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    // 右ボタン
                    Button(
                        onClick = { movePlayer(1, 0) },
                        modifier = Modifier.width(72.dp)
                    ) {
                        Text("→", fontSize = 24.sp)
                    }
                }

                // 下ボタン
                Button(
                    onClick = { movePlayer(0, 1) },
                    modifier = Modifier.width(72.dp)
                ) {
                    Text("↓", fontSize = 24.sp)
                }
            }
        }
    } else if(gameState == "gameover") {
        // ゲームオーバー画面
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "GAME OVER",
                color = Color.Red,
                fontSize = 36.sp
            )

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "You Died...",
                color = Color.White,
                fontSize = 20.sp
            )

            Spacer(modifier = Modifier.height(30.dp))

            Text(
                text = "Floor: $floorCount",
                color = Color.White,
                fontSize = 18.sp
            )

            Text(
                text = "Score: $score",
                color = Color.White,
                fontSize = 18.sp
            )

            Spacer(modifier = Modifier.height(40.dp))

            // リトライボタン
            Button(
                onClick = {
                    // 初期値に戻す
                    startTime = System.currentTimeMillis()
                    clearTime = 0L
                    hp = 3
                    maxHp = 3
                    level = 1
                    exp = 0
                    score = 0
                    floorCount = 1
                    collectedKeys = 0
                    requiredKeys = getRequiredKeys(1)

                    map = generateMaze(9, requiredKeys)
                    enemies = generateEnemies(map, floorCount)

                    playerX = 1
                    playerY = 1

                    gameState = "playing"
                }
            ) {
                Text("RETRY")
            }

            // タイトルに戻るボタン
            Button(
                onClick = {
                    score = 0
                    gameState = "title"
                }
            ) {
                Text("TITLE")
            }
        }
    } else {
        // ゲームクリア画面
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "GAME CLEAR!",
                color = Color.Yellow,
                fontSize = 36.sp
            )

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "Congratulations!",
                color = Color.White,
                fontSize = 20.sp
            )

            Spacer(modifier = Modifier.height(30.dp))

            Text(
                text = "Floor: $floorCount",
                color = Color.White,
                fontSize = 18.sp
            )

            Text(
                text = "Score: $score",
                color = Color.White,
                fontSize = 18.sp
            )

            Text(
                text = "Best Score: $bestScore",
                color = Color.Yellow,
                fontSize = 18.sp
            )

            Text(
                text = "Clear Time: ${
                    "%02d:%02d".format(
                        clearTime / 60000,
                        (clearTime / 1000) % 60
                    )
                }",
                color = Color.White,
                fontSize = 18.sp
            )

            Spacer(modifier = Modifier.height(40.dp))

            // リトライボタン
            Button(
                onClick = {
                    // 初期値に戻す
                    startTime = System.currentTimeMillis()
                    clearTime = 0L
                    hp = 3
                    maxHp = 3
                    level = 1
                    exp = 0
                    score = 0
                    floorCount = 1
                    collectedKeys = 0
                    requiredKeys = getRequiredKeys(1)

                    map = generateMaze(9, requiredKeys)
                    enemies = generateEnemies(map, floorCount)

                    playerX = 1
                    playerY = 1

                    gameState = "playing"
                }
            ) {
                Text("RETRY")
            }

            // タイトルに戻るボタン
            Button(
                onClick = {
                    score = 0
                    gameState = "title"
                }
            ) {
                Text("TITLE")
            }
        }
    }
}