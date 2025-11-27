package Project.Common;

public class PointsPayload extends Payload {
    //instance data
    private long targetClientId = Constants.DEFAULT_CLIENT_ID;
    private int points;

    //constructor
    public PointsPayload() {
        setPayloadType(PayloadType.POINTS);
    }


    //getters and setters for TargetClientId
    public long getTargetClientId() {
        return this.targetClientId;
    }

    public void setTargetClientId(long targetClientId) {
        this.targetClientId = targetClientId;
    }


    //getters and setters for points
    public int getPoints() {
        return this.points;
    }

    public void setPoints(int points) {
        this.points = points;
    }


    @Override
    public String toString() {
        return super.toString() + String.format(" Target Client: (%s) Points: (%s)", this.targetClientId, this.points);
    }

    

}
