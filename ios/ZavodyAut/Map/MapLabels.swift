import Foundation
import MapLibre

/// The OpenFreeMap styles label places in English first ("Prague", "Czechia"): switch them to
/// Czech, the local name where there is no Czech one (android/…/ui/RaceMap.kt does the same).
enum MapLabels {
    /// True for a label showing a place's name (its text expression as JSON);
    /// road numbers (`ref`) and house numbers stay.
    static func showsPlaceName(_ json: String?) -> Bool {
        guard let json else { return false }
        return json.range(of: #""name[:_"]"#, options: .regularExpression) != nil
    }

    static func czech(_ style: MLNStyle) {
        let czech = NSExpression(mglJSONObject: ["coalesce", ["get", "name:cs"], ["get", "name:latin"], ["get", "name"]])
        for case let layer as MLNSymbolStyleLayer in style.layers {
            guard let text = layer.text,
                  let data = try? JSONSerialization.data(withJSONObject: text.mgl_jsonExpressionObject, options: [.fragmentsAllowed]),
                  showsPlaceName(String(data: data, encoding: .utf8))
            else { continue }
            layer.text = czech
        }
    }
}
