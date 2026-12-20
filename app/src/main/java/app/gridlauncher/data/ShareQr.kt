package app.gridlauncher.data

object ShareQr {
    const val PART_SIZE = 1000

    private const val PART_TAG = "GLP2:"
    private const val OLD_PART_TAG = "GLP1:"

    fun parts(code: String): List<String> {
        val qr = ShareCode.forQr(code)
        if (qr.length <= PART_SIZE) return listOf(qr)
        val body = qr.removePrefix("GL2:")
        val pieces = body.chunked(PART_SIZE - 20)
        val id = (code.hashCode() and 0xFFFF).toString(16).uppercase().padStart(4, '0')
        return pieces.mapIndexed { i, piece -> "$PART_TAG$id:${i + 1}/${pieces.size}:$piece" }
    }

    sealed interface Progress {
        data class Complete(val code: String) : Progress

        data class Partial(val have: Int, val total: Int) : Progress

        data object NotACode : Progress
    }

    class Assembler {
        private var tag: String? = null
        private var id: String? = null
        private var total = 0
        private val pieces = mutableMapOf<Int, String>()

        fun add(text: String): Progress {
            val t = text.trim { it == '\n' || it == '\r' || it == '\t' }
            val partTag = when {
                t.startsWith(PART_TAG) -> PART_TAG
                t.startsWith(OLD_PART_TAG) -> OLD_PART_TAG
                else -> null
            }
            if (partTag == null) {
                val whole = t.trim()
                return if (whole.startsWith("GL1:") || whole.startsWith("GL2:") || whole.startsWith("{")) Progress.Complete(if (whole.startsWith("GL2:")) t.trimStart() else whole) else Progress.NotACode
            }
            val fields = t.removePrefix(partTag).split(':', limit = 3)
            if (fields.size != 3) return Progress.NotACode
            val (partId, position, piece) = fields
            val (index, count) = position.split('/').mapNotNull { it.toIntOrNull() }.takeIf { it.size == 2 } ?: return Progress.NotACode
            if (count < 1 || index !in 1..count) return Progress.NotACode
            if (partTag != tag || partId != id || count != total) {
                tag = partTag
                id = partId
                total = count
                pieces.clear()
            }
            pieces[index] = piece
            if (pieces.size < total) return Progress.Partial(pieces.size, total)
            val body = (1..total).joinToString("") { pieces.getValue(it) }
            return Progress.Complete(if (partTag == PART_TAG) "GL2:$body" else body)
        }

        fun missing(): List<Int> = (1..total).filter { it !in pieces }

        fun counts(): Pair<Int, Int> = pieces.size to total

        fun reset() {
            tag = null
            id = null
            total = 0
            pieces.clear()
        }
    }
}
