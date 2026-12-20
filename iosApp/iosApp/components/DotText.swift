import SwiftUI
import Shared

/// Dot-matrix text. Only used when `FeatureFlags.DOT_MATRIX_DIGITS` is on.
struct DotText: View {
    let text: String
    let dot: CGFloat
    let color: Color

    var body: some View {
        let matrix = DotMatrix(text: text)
        let pitch = dot * CGFloat(DotMatrix.companion.PITCH)
        Canvas { context, _ in
            for row in 0..<matrix.rows {
                for col in 0..<matrix.cols where matrix.lit(col: col, row: row) {
                    let origin = CGPoint(x: CGFloat(col) * pitch, y: CGFloat(row) * pitch)
                    let rect = CGRect(origin: origin, size: CGSize(width: dot, height: dot))
                    context.fill(Path(ellipseIn: rect), with: .color(color))
                }
            }
        }
        .frame(
            width: pitch * CGFloat(max(matrix.cols - 1, 0)) + dot,
            height: pitch * CGFloat(matrix.rows - 1) + dot
        )
    }
}
