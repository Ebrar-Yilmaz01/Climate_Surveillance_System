import { sendSignal } from "../utilities/LEDApi";
import { Button } from "primereact/button";

export default function LEDView() {

    const handleClick = async () => {
        try {
            await sendSignal();
            console.log("Signal gesendet");
        } catch (error) {
            console.error("Fehler:", error);
        }
    };

    return (
        <div style={{ padding: "2rem" }}>
            <h1>LED Signal</h1>
            <Button label="Send Signal" onClick={handleClick} />
        </div>
    );
}