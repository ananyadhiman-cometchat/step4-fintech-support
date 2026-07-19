import SwiftUI

struct ShimmerModifier: ViewModifier {
    @State private var phase: CGFloat = 0

    func body(content: Content) -> some View {
        content
            .overlay(
                GeometryReader { geo in
                    LinearGradient(
                        stops: [
                            .init(color: .clear, location: 0),
                            .init(color: .white.opacity(0.5), location: 0.3),
                            .init(color: .clear, location: 0.6)
                        ],
                        startPoint: .init(x: phase - 0.3, y: 0),
                        endPoint: .init(x: phase + 0.3, y: 0)
                    )
                }
            )
            .onAppear {
                withAnimation(.linear(duration: 1.2).repeatForever(autoreverses: false)) {
                    phase = 1.3
                }
            }
    }
}

extension View {
    func shimmer() -> some View { modifier(ShimmerModifier()) }
}

struct SkeletonRect: View {
    var height: CGFloat = 16
    var cornerRadius: CGFloat = 4

    var body: some View {
        RoundedRectangle(cornerRadius: cornerRadius)
            .fill(Color(.systemGray5))
            .frame(height: height)
            .shimmer()
    }
}

struct TicketSkeletonCard: View {
    var body: some View {
        VStack(alignment: .leading, spacing: 10) {
            SkeletonRect(height: 18, cornerRadius: 4)
            SkeletonRect(height: 14, cornerRadius: 4).frame(width: 200)
            HStack(spacing: 8) {
                SkeletonRect(height: 24, cornerRadius: 12).frame(width: 70)
                SkeletonRect(height: 24, cornerRadius: 12).frame(width: 60)
            }
        }
        .padding()
        .background(Color(.systemBackground))
        .cornerRadius(12)
        .shadow(color: .black.opacity(0.06), radius: 4, y: 2)
    }
}

struct TransactionSkeletonRow: View {
    var body: some View {
        HStack(spacing: 12) {
            Circle()
                .fill(Color(.systemGray5))
                .frame(width: 44, height: 44)
                .shimmer()
            VStack(alignment: .leading, spacing: 8) {
                SkeletonRect(height: 15, cornerRadius: 4)
                SkeletonRect(height: 13, cornerRadius: 4).frame(width: 140)
            }
            Spacer()
            SkeletonRect(height: 15, cornerRadius: 4).frame(width: 70)
        }
        .padding(.vertical, 4)
    }
}

struct UserSkeletonRow: View {
    var body: some View {
        HStack(spacing: 12) {
            Circle()
                .fill(Color(.systemGray5))
                .frame(width: 40, height: 40)
                .shimmer()
            VStack(alignment: .leading, spacing: 8) {
                SkeletonRect(height: 14, cornerRadius: 4)
                SkeletonRect(height: 12, cornerRadius: 4).frame(width: 120)
            }
            Spacer()
        }
        .padding(.vertical, 4)
    }
}

struct DetailSkeletonView: View {
    var body: some View {
        VStack(alignment: .leading, spacing: 16) {
            SkeletonRect(height: 24, cornerRadius: 6)
            SkeletonRect(height: 18, cornerRadius: 4).frame(width: 200)
            HStack(spacing: 8) {
                SkeletonRect(height: 28, cornerRadius: 14).frame(width: 80)
                SkeletonRect(height: 28, cornerRadius: 14).frame(width: 70)
            }
            Divider()
            SkeletonRect(height: 14, cornerRadius: 4)
            SkeletonRect(height: 14, cornerRadius: 4)
            SkeletonRect(height: 14, cornerRadius: 4).frame(width: 240)
        }
        .padding()
    }
}
