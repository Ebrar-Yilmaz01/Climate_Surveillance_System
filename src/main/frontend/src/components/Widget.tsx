import { useNavigate } from "react-router-dom";

function Widget({ title, route }: { title: string; route: string }) {
    const navigate = useNavigate();

    const handleActivate = () => navigate(route);

    return (
        <div
            className="widget"
            role="button"
            tabIndex={0}
            onClick={handleActivate}
            onKeyDown={(e) => {
                if (e.key === "Enter" || e.key === " ") {
                    e.preventDefault();
                    handleActivate();
                }
            }}
        >
            <h2>{title}</h2>
        </div>
    );
}

export default Widget;