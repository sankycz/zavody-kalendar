import SwiftUI

/// All races of the list (same filters) on the map with a strip of cards at the bottom (web/src/MapView.tsx).
/// Tapping a dot scrolls the strip to its race, swiping the strip flies the map to the race in the middle.
struct MapScreen: View {
    @Environment(AppModel.self) private var model
    @Environment(\.colorScheme) private var scheme
    @State private var focus: MapFocus?
    @State private var scrolled: String?
    @State private var seq = 0
    @State private var overview = 0
    @State private var showFilters = false

    /// Card strip plus the tab bar under it; the map keeps this area free.
    private static let stripInset: CGFloat = 220

    var body: some View {
        let events = model.visible(mode: .all, search: "")
        let located = events.filter { $0.lat != nil && $0.lng != nil }
        ZStack(alignment: .bottom) {
            RaceMapView(events: events, tone: model.mapTone, focus: focus, overview: overview, bottomInset: Self.stripInset) { id in
                choose(id)
                withAnimation(Theme.spring) { scrolled = id }
            }
            .ignoresSafeArea(edges: [.horizontal, .bottom])

            if located.isEmpty {
                Text("Žádný závod se známou polohou.")
                    .font(.subheadline)
                    .foregroundStyle(.secondary)
                    .padding(.horizontal, 16)
                    .padding(.vertical, 8)
                    .glassCard(radius: 18)
                    .padding(16)
            } else {
                strip(located)
            }
        }
        .onChange(of: located.map(\.id), initial: true) { _, ids in
            // Start at the first race of the list (the next one).
            guard let first = ids.first, !ids.contains(focus?.id ?? "") else { return }
            choose(first)
            scrolled = first
        }
        .onChange(of: scrolled) { _, id in
            if let id, id != focus?.id { choose(id) }
        }
        .overlay(alignment: .top) {
            if let since = model.offlineSince {
                OfflineBadge(since: since).padding(.top, 8)
            }
        }
        .navigationTitle("Mapa")
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItem(placement: .topBarLeading) {
                Button { overview += 1 } label: {
                    Label("Celá ČR", systemImage: "arrow.down.right.and.arrow.up.left")
                }
            }
            // The light mode has only the light map.
            if scheme == .dark {
                ToolbarItem(placement: .primaryAction) { toneMenu }
            }
            ToolbarItem(placement: .primaryAction) { FilterButton(showFilters: $showFilters) }
        }
        .sheet(isPresented: $showFilters) {
            FilterSheet()
                .presentationDetents([.medium, .large])
                .presentationBackground(.regularMaterial)
        }
        .navigationDestination(for: EventRoute.self) { route in
            EventDetailView(id: route.id)
        }
        .sensoryFeedback(.selection, trigger: focus?.id)
    }

    private func choose(_ id: String) {
        seq += 1
        focus = MapFocus(id: id, seq: seq)
    }

    private var toneMenu: some View {
        @Bindable var model = model
        return Menu {
            Picker("Jas mapy", selection: $model.mapTone) {
                ForEach(MapTone.allCases) { Text($0.label).tag($0) }
            }
        } label: {
            Label("Jas mapy", systemImage: "circle.lefthalf.filled")
        }
    }

    private func strip(_ located: [RaceEvent]) -> some View {
        GeometryReader { proxy in
            let cardWidth = min(proxy.size.width * 0.84, 360)
            ScrollView(.horizontal) {
                LazyHStack(alignment: .bottom, spacing: 10) {
                    ForEach(located) { e in
                        NavigationLink(value: EventRoute(id: e.id, source: "map")) {
                            EventCard(event: e)
                                // The dark glass card needs a darker base over the light map.
                                .background(.black.opacity(scheme == .dark && model.mapTone == .light ? 0.55 : 0), in: RoundedRectangle(cornerRadius: 22, style: .continuous))
                        }
                        .buttonStyle(PressStyle())
                        .frame(width: cardWidth)
                        .id(e.id)
                        .scrollTransition(.interactive, axis: .horizontal) { card, phase in
                            card.scaleEffect(phase.isIdentity ? 1 : 0.94).opacity(phase.isIdentity ? 1 : 0.85)
                        }
                    }
                }
                .scrollTargetLayout()
            }
            .contentMargins(.horizontal, (proxy.size.width - cardWidth) / 2, for: .scrollContent)
            .scrollTargetBehavior(.viewAligned)
            .scrollPosition(id: $scrolled, anchor: .center)
            .scrollIndicators(.hidden)
            .frame(height: proxy.size.height, alignment: .bottom)
        }
        .frame(height: 170)
        .padding(.bottom, 8)
    }
}
